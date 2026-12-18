package mx.com.rocketnegocios.beans;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcDocumentosSatJobTbl;

/**
 * Reglas del envío programado de la Constancia de situación fiscal y la Opinión
 * de cumplimiento por correo: cuándo toca, qué se valida al guardar y qué hacer
 * cuando termina un lote. No usa la BD ni el contenedor, para poder probarlas.
 *
 * <p>El envío es mensual: el usuario elige el día (1 a {@value #DIA_MAXIMO}, para
 * que exista en todos los meses) y la hora. Se insiste hasta que salgan todos los
 * documentos elegidos y se mandan juntos en un solo correo: las primeras
 * {@value #MAX_RONDAS_POR_HORA} rondas cada hora y después una vez al día, hasta
 * la fecha del mes siguiente. Cada ronda ya trae sus propios reintentos
 * ({@code ReintentosDocumentosSat}). Una falla del SAT no se avisa; lo que el
 * usuario debe arreglar (e.firma, alerta del SAT) se avisa una vez por periodo.
 */
public final class PlanEnvioDocumentosSat {

    public static final int DIA_MAXIMO = 28;

    /** Rondas que se reintentan cada hora; después, una vez al día. */
    public static final int MAX_RONDAS_POR_HORA = 3;

    static final String MENSAJE_DIA_HORA = "Elige un día del 1 al " + DIA_MAXIMO + " y una hora de 0 a 23.";
    static final String MENSAJE_SIN_DOCUMENTOS = "Elige al menos un documento: Constancia u Opinión.";
    static final String MENSAJE_SIN_CORREO = "Tu cuenta no tiene correo electrónico. Agrégalo en tus datos de usuario para activar el envío.";

    private static final String SEPARADOR = ",";

    /**
     * Fallas que pueden salir bien más tarde: el SAT no respondió, un error que no
     * se reconoció o un reinicio del servidor. Una alerta del SAT o la falta de
     * e.firma vigente no cambian por reintentar.
     */
    private static final List<String> FALLAS_PASAJERAS = Arrays.asList(
            EjecutorLotesDocumentosSat.MENSAJE_SAT_SIN_RESPUESTA,
            EjecutorLotesDocumentosSat.MENSAJE_ERROR_GENERICO,
            DespachadorDocumentosSat.MENSAJE_INTERRUMPIDO);

    private PlanEnvioDocumentosSat() {
    }

    /**
     * Primer envío programado (día {@code dia} a las {@code hora}:00) posterior a
     * {@code desde}. Si ya pasó este mes, toca el mes siguiente.
     *
     * @throws IllegalArgumentException si el día no está entre 1 y {@value #DIA_MAXIMO}
     *         o la hora entre 0 y 23
     */
    public static LocalDateTime siguienteEnvio(int dia, int hora, LocalDateTime desde) {
        if (!diaYHoraValidos(dia, hora)) {
            throw new IllegalArgumentException(MENSAJE_DIA_HORA);
        }
        LocalDateTime esteMes = desde.withDayOfMonth(dia).withHour(hora).withMinute(0).withSecond(0).withNano(0);
        return esteMes.isAfter(desde) ? esteMes : esteMes.plusMonths(1);
    }

    /**
     * Revisa lo que el usuario quiere guardar.
     *
     * @param email correo de la cuenta del usuario, adonde se envía
     * @return el mensaje para el usuario, o null si se puede guardar
     */
    public static String validar(boolean activo, int dia, int hora, boolean constancia, boolean opinion, String email) {
        if (!diaYHoraValidos(dia, hora)) {
            return MENSAJE_DIA_HORA;
        }
        if (!activo) {
            return null;
        }
        if (!constancia && !opinion) {
            return MENSAJE_SIN_DOCUMENTOS;
        }
        if (email == null || email.trim().isEmpty()) {
            return MENSAJE_SIN_CORREO;
        }
        return null;
    }

    /** Toca mandar a generar: está encendido, ya llegó la fecha y no hay un lote en curso. */
    public static boolean tocaEnviar(boolean activo, Date siguienteEnvio, String loteEnCurso, Date ahora) {
        return activo && siguienteEnvio != null && loteEnCurso == null && !siguienteEnvio.after(ahora);
    }

    public static boolean esFallaPasajera(String mensaje) {
        return mensaje != null && FALLAS_PASAJERAS.contains(mensaje);
    }

    /** El lote tiene trabajos y ninguno sigue pendiente o en proceso. */
    public static boolean loteTerminado(List<RnGcDocumentosSatJobTbl> trabajos) {
        if (trabajos == null || trabajos.isEmpty()) {
            return false;
        }
        for (RnGcDocumentosSatJobTbl trabajo : trabajos) {
            if (trabajo.isActivo()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reparte los trabajos de un lote terminado: los listos se guardan para el
     * correo y todo lo demás se vuelve a generar. Lo que no se arregla
     * reintentando queda además en {@link Ronda#getPorArreglar()} para avisarle
     * al usuario.
     */
    public static Ronda evaluar(List<RnGcDocumentosSatJobTbl> trabajos) {
        Ronda resultado = new Ronda();
        for (RnGcDocumentosSatJobTbl trabajo : trabajos) {
            if (trabajo.isListo()) {
                resultado.listos.add(trabajo);
                continue;
            }
            resultado.reintentar.add(trabajo.getTipo());
            // Un EXPIRADO es un PDF que se borró antes del correo: solo se genera otra vez.
            boolean pasajera = RnGcDocumentosSatJobTbl.ESTADO_EXPIRADO.equals(trabajo.getEstado())
                    || esFallaPasajera(trabajo.getMensaje());
            if (!pasajera) {
                resultado.porArreglar.add(trabajo);
            }
        }
        return resultado;
    }

    /**
     * Cuándo se intenta otra vez tras una ronda que no completó el envío: cada
     * hora en las primeras rondas y después al día siguiente a la hora
     * programada. Si el usuario debe arreglar algo, una vez al día desde el inicio.
     *
     * @param rondaTerminada número de la ronda que acaba de terminar (1 es la primera)
     */
    public static LocalDateTime siguienteIntento(int rondaTerminada, boolean hayQueArreglar, int hora, LocalDateTime ahora) {
        if (!hayQueArreglar && rondaTerminada < MAX_RONDAS_POR_HORA) {
            return ahora.plusHours(1);
        }
        return ahora.toLocalDate().plusDays(1).atTime(hora, 0);
    }

    /**
     * Fin del periodo: un mes después de que empezó. No depende del día ni de la
     * hora programados, que el usuario puede cambiar a mitad del periodo.
     */
    public static LocalDateTime finDelPeriodo(LocalDateTime inicioPeriodo) {
        return inicioPeriodo.plusMonths(1);
    }

    /** El intento cae antes del fin del periodo. */
    public static boolean dentroDelPeriodo(LocalDateTime intento, LocalDateTime inicioPeriodo) {
        return intento.isBefore(finDelPeriodo(inicioPeriodo));
    }

    /** Ids de trabajos para guardar en una columna; null si no hay ninguno. */
    public static String unirIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return null;
        }
        List<String> textos = new ArrayList<>();
        for (Integer id : ids) {
            textos.add(String.valueOf(id));
        }
        return String.join(SEPARADOR, textos);
    }

    public static List<Integer> separarIds(String ids) {
        List<Integer> lista = new ArrayList<>();
        for (String id : separar(ids)) {
            lista.add(Integer.valueOf(id.trim()));
        }
        return lista;
    }

    /** Tipos de documento elegidos, siempre en el mismo orden: Constancia y luego Opinión. */
    public static List<String> tiposElegidos(boolean constancia, boolean opinion) {
        List<String> tipos = new ArrayList<>();
        if (constancia) {
            tipos.add(RnGcDocumentosSatJobTbl.TIPO_CONSTANCIA);
        }
        if (opinion) {
            tipos.add(RnGcDocumentosSatJobTbl.TIPO_OPINION);
        }
        return tipos;
    }

    /** Tipos para la columna de pendientes; null si no hay ninguno. */
    public static String unir(List<String> tipos) {
        return tipos == null || tipos.isEmpty() ? null : String.join(SEPARADOR, tipos);
    }

    public static List<String> separar(String tipos) {
        if (tipos == null || tipos.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.asList(tipos.split(SEPARADOR));
    }

    private static boolean diaYHoraValidos(int dia, int hora) {
        return dia >= 1 && dia <= DIA_MAXIMO && hora >= 0 && hora <= 23;
    }

    /** Resultado de una ronda terminada. */
    public static final class Ronda {

        private final List<RnGcDocumentosSatJobTbl> listos = new ArrayList<>();
        private final List<String> reintentar = new ArrayList<>();
        private final List<RnGcDocumentosSatJobTbl> porArreglar = new ArrayList<>();

        /** Trabajos con su PDF listo. */
        public List<RnGcDocumentosSatJobTbl> getListos() {
            return listos;
        }

        /** Tipos de documento que se vuelven a generar en el siguiente intento. */
        public List<String> getReintentar() {
            return reintentar;
        }

        /** Fallas que reintentar no arregla (e.firma, alerta del SAT): se avisan al usuario. */
        public List<RnGcDocumentosSatJobTbl> getPorArreglar() {
            return porArreglar;
        }
    }
}
