package mx.com.rocketnegocios.util;

import java.util.Date;
import mx.com.rocketnegocios.entities.RnGcNomEstadosTbl;
import mx.com.rocketnegocios.entities.RnGcNomRiesgopuestoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipocontratoTbl;
import mx.com.rocketnegocios.entities.RnGcNomTipojornadaTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimenTbl;
import mx.com.rocketnegocios.entities.RnGcNomTiporegimencontratacionTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;

/**
 * Una fila de la hoja «Trabajadores» ya validada (obligatorios y duplicados) convertida en trabajador con
 * sus catálogos. Salariados y asimilados van por la misma rama; cambia lo que se exige:
 * <ul>
 * <li>Salariado: fecha de inicio, riesgo del puesto y tipo de jornada obligatorios y del catálogo.</li>
 * <li>Asimilado: la fecha solo se revisa si viene; riesgo, jornada y los demás datos de sueldos no se
 * guardan ({@link TipoTrabajador#quitarDatosQueNoLleva}).</li>
 * </ul>
 * El orden de revisión es el de las dos ramas que había antes, para que cada fila siga recibiendo el
 * mismo mensaje. No. empleado, usuario y fechas de registro los pone quien guarda.
 */
public final class CargaTrabajador {

    private CargaTrabajador() {
    }

    /** Búsqueda de cada catálogo por su descripción; {@code null} si no existe. */
    public interface Catalogos {

        RnGcNomTiporegimenTbl regimen(String descripcion);

        RnGcNomTiporegimencontratacionTbl regimenContratacion(String descripcion);

        RnGcNomEstadosTbl estado(String nombre);

        RnGcNomRiesgopuestoTbl riesgo(String descripcion);

        RnGcNomTipocontratoTbl contrato(String descripcion);

        RnGcNomTipojornadaTbl jornada(String descripcion);
    }

    /** Las columnas A a U de la fila, sin espacios a los lados; el tipo ya es «Salariado» o «Asimilado». */
    public static final class Fila {

        final String tipo;
        final String nombre;
        final String apPaterno;
        final String apMaterno;
        final String curp;
        final String rfc;
        final String regimenFiscal;
        final String nss;
        final String fechaInicio;
        final String salarioBase;
        final String sdi;
        final String entidad;
        final String codigoPostal;
        final String regimenContratacion;
        final String riesgo;
        final String contrato;
        final String jornada;
        final String sindicalizado;
        final String email;
        final String observaciones;
        final String puesto;

        private Fila(String[] c) {
            tipo = c[0];
            nombre = c[1];
            apPaterno = c[2];
            apMaterno = c[3];
            curp = c[4];
            rfc = c[5];
            regimenFiscal = c[6];
            nss = c[7];
            fechaInicio = c[8];
            salarioBase = c[9];
            sdi = c[10];
            entidad = c[11];
            codigoPostal = c[12];
            regimenContratacion = c[13];
            riesgo = c[14];
            contrato = c[15];
            jornada = c[16];
            sindicalizado = c[17];
            email = c[18];
            observaciones = c[19];
            puesto = c[20];
        }

        /** Celdas A a U en orden; {@code null} cuenta como vacía. */
        public static Fila deCeldas(String[] celdas) {
            String[] c = new String[21];
            for (int i = 0; i < c.length; i++) {
                c[i] = i < celdas.length && celdas[i] != null ? celdas[i].trim() : "";
            }
            return new Fila(c);
        }
    }

    /** El trabajador listo para guardar, o el motivo por el que la fila se rechaza. */
    public static final class Resultado {

        private final RnGcTrabajadoresTbl trabajador;
        private final String error;

        private Resultado(RnGcTrabajadoresTbl trabajador, String error) {
            this.trabajador = trabajador;
            this.error = error;
        }

        public RnGcTrabajadoresTbl getTrabajador() {
            return trabajador;
        }

        public String getError() {
            return error;
        }
    }

    private static Resultado rechazo(String motivo) {
        return new Resultado(null, motivo);
    }

    /** Régimen de contratación y tipo de contrato que corresponden al tipo de trabajador y al régimen. */
    public static String errorCombinacion(String tipoEmpleado, String claveRegimen,
            RnGcNomTiporegimencontratacionTbl regimenContratacion, String claveContrato) {
        String error = TipoTrabajador.errorRegimenContratacion(tipoEmpleado,
                regimenContratacion == null ? null : regimenContratacion.getCveTipoRegimenContratacion());
        return error != null ? error : TipoTrabajador.errorContrato(tipoEmpleado, claveRegimen, claveContrato);
    }

    public static Resultado construir(Fila f, Catalogos catalogos) {
        boolean salariado = TipoTrabajador.SALARIADO.equalsIgnoreCase(f.tipo);

        Date fecha = null;
        if (salariado || !f.fechaInicio.isEmpty()) {
            fecha = PlantillaTrabajadores.fechaInicio(f.fechaInicio);
            if (fecha == null) {
                return rechazo("fecha inicio laboral inválida '" + f.fechaInicio + "' (formato esperado aaaa-mm-dd).");
            }
        }

        RnGcNomTiporegimenTbl regimen = catalogos.regimen(f.regimenFiscal);
        if (regimen == null || regimen.getCveTipoRegimen() == null) {
            return rechazo("régimen fiscal no válido '" + f.regimenFiscal + "'.");
        }

        RnGcNomTiporegimencontratacionTbl contratacion = null;
        if (!salariado) {
            contratacion = catalogos.regimenContratacion(f.regimenContratacion);
            if (contratacion == null || contratacion.getCveTipoRegimenContratacion() == null) {
                return rechazo("régimen de contratación no válido '" + f.regimenContratacion + "'.");
            }
        }

        RnGcNomEstadosTbl entidad = f.entidad.isEmpty() ? null : catalogos.estado(f.entidad);
        String errorEntidad = PlantillaTrabajadores.errorCatalogo("entidad federativa no válida", f.entidad,
                entidad != null && (!salariado || entidad.getNombre() != null));
        if (errorEntidad != null) {
            return rechazo(errorEntidad);
        }

        RnGcNomRiesgopuestoTbl riesgo = null;
        if (salariado) {
            riesgo = catalogos.riesgo(f.riesgo);
            if (riesgo == null || riesgo.getCveRiesgoPuesto() == null) {
                return rechazo("riesgo del puesto no válido '" + f.riesgo + "'.");
            }
        }

        RnGcNomTipocontratoTbl contrato = f.contrato.isEmpty() ? null : catalogos.contrato(f.contrato);
        String errorContrato = PlantillaTrabajadores.errorCatalogo("tipo de contrato no válido", f.contrato,
                contrato != null && (!salariado || contrato.getCveTipoContrato() != null));
        if (errorContrato != null) {
            return rechazo(errorContrato);
        }

        RnGcNomTipojornadaTbl jornada = null;
        if (salariado) {
            jornada = catalogos.jornada(f.jornada);
            if (jornada == null || jornada.getCveTipoJornada() == null) {
                return rechazo("tipo de jornada no válido '" + f.jornada + "'.");
            }
            contratacion = catalogos.regimenContratacion(f.regimenContratacion);
            if (contratacion == null || contratacion.getCveTipoRegimenContratacion() == null) {
                return rechazo("régimen de contratación no válido '" + f.regimenContratacion + "'.");
            }
        }

        String errorCombinacion = errorCombinacion(f.tipo, regimen.getCveTipoRegimen(), contratacion,
                contrato == null ? null : contrato.getCveTipoContrato());
        if (errorCombinacion != null) {
            return rechazo(errorCombinacion);
        }

        RnGcTrabajadoresTbl t = new RnGcTrabajadoresTbl();
        t.setTipoEmpleado(salariado ? TipoTrabajador.SALARIADO : TipoTrabajador.ASIMILADO);
        t.setNombre(f.nombre.toUpperCase());
        t.setApPaterno(f.apPaterno.toUpperCase());
        t.setApMaterno(f.apMaterno.toUpperCase());
        t.setNombreCompleto(f.nombre.toUpperCase() + " " + f.apPaterno.toUpperCase() + " " + f.apMaterno.toUpperCase());
        t.setCurp(f.curp.toUpperCase());
        t.setRfc(f.rfc.toUpperCase());
        t.setTipoPersona(regimen.getCveTipoRegimen());
        t.setRegimenFicalId(regimen);
        t.setNss(f.nss.toUpperCase());
        t.setFechaInicio(fecha);
        t.setSalarioBase(f.salarioBase);
        t.setSdi(f.sdi);
        t.setEstadoId(entidad == null ? null : entidad.getId());
        t.setEntidadFederativaId(entidad);
        t.setCodigoPostal(f.codigoPostal);
        t.setRegimenContratacionId(contratacion);
        t.setRiesgoPuestoTblId(riesgo);
        t.setTipoContratoId(contrato == null ? null : contrato.getId());
        t.setTipoJornadaTblId(jornada);
        t.setSindicalizado("si".equalsIgnoreCase(f.sindicalizado) ? "S" : "N");
        t.setPuesto(f.puesto.isEmpty() ? null : f.puesto);
        // El correo es opcional; vacío se guarda como nulo.
        t.setEmail1(f.email.trim().isEmpty() ? null : f.email.trim().toLowerCase());
        t.setObservaciones(f.observaciones);
        // El asimilado no lleva datos de sueldos aunque vengan en la plantilla.
        TipoTrabajador.quitarDatosQueNoLleva(t);
        return new Resultado(t, null);
    }
}
