package mx.com.rocketnegocios.util.listanegra;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;

/**
 * CTR-12: lee los CSV del SAT de las listas 69-B y 69-B Bis
 * (https://www.sat.gob.mx/minisitio/DatosAbiertos/contribuyentes_publicados.html).
 *
 * Los archivos traen líneas de título antes del encabezado, los nombres pueden traer
 * saltos de línea entre comillas, el 69-B Bis viene en Windows-1252 y el 69-B en UTF-8
 * con la "Ñ" ya reemplazada por U+FFFD desde el SAT.
 */
public final class ListaNegraCsv {

    public static final Pattern RFC_VALIDO = Pattern.compile("[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}");

    /** Máscara que usa el SAT cuando no publica el RFC (solo X, de 11 a 13 caracteres). */
    public static final Pattern RFC_NO_PUBLICADO = Pattern.compile("X{11,13}");

    /**
     * RFC genéricos de público en general y de residentes en el extranjero. No son un
     * contribuyente, pero el listado de créditos firmes los trae: si se buscaran, cualquier
     * factura a esos RFC saldría como «en lista negra».
     */
    private static final java.util.Set<String> RFC_GENERICOS = new java.util.HashSet<>(Arrays.asList("XAXX010101000", "XEXX010101000"));

    /** True si es el RFC genérico de público en general o de extranjeros. */
    public static boolean esRfcGenerico(String rfc) {
        return RFC_GENERICOS.contains(limpiarRfc(rfc));
    }

    /** Título del CSV: "Información actualizada al 31 de octubre de 2026; ...". */
    static final Pattern ACTUALIZADA_AL = Pattern.compile("actualizada al (\\d{1,2}) de ([a-z]+) de (\\d{4})", Pattern.CASE_INSENSITIVE);

    private static final List<String> MESES = Arrays.asList("enero", "febrero", "marzo", "abril", "mayo", "junio",
            "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre");

    private ListaNegraCsv() {
    }

    /** Resultado de leer un archivo CSV. */
    public static class Resultado {

        private final List<RnGcListaNegraTbl> filas = new ArrayList<>();
        private final List<RnGcListaNegraTbl> sinRfc = new ArrayList<>();
        private final List<String> errores = new ArrayList<>();
        private final List<String> repetidos = new ArrayList<>();
        private String error;
        private Date actualizadoAl;

        /**
         * Fecha de "Información actualizada al ..." del título del archivo: es la fecha de la
         * publicación del SAT. Null si el título no la trae.
         */
        public Date getActualizadoAl() {
            return actualizadoAl;
        }

        public List<RnGcListaNegraTbl> getFilas() {
            return filas;
        }

        /**
         * Contribuyentes que el SAT publica sin RFC (viene como {@code XXXXXXXXXXXX}): traen
         * nombre y situación, se guardan con RFC vacío y no cuentan como error.
         */
        public List<RnGcListaNegraTbl> getSinRfc() {
            return sinRfc;
        }

        /** Registros que no se cargaron, con el motivo ("Registro 12: RFC ..."). */
        public List<String> getErrores() {
            return errores;
        }

        /**
         * Episodios de un RFC que vienen más de una vez y no se muestran: se queda el del último
         * movimiento y los demás se informan aquí (los abiertos se guardan aparte, CTR-12.2).
         */
        public List<String> getRepetidos() {
            return repetidos;
        }

        /** Error que rechaza el archivo completo; null si el archivo se leyó. */
        public String getError() {
            return error;
        }
    }

    /** Folio de la cabecera de una carga del CSV: "SAT 69-B actualizado al 31/10/2026". */
    public static String folio(TipoListaNegra tipo, Date actualizadoAl) {
        return "SAT " + tipo.getEtiqueta() + " actualizado al " + new java.text.SimpleDateFormat("dd/MM/yyyy").format(actualizadoAl);
    }

    /** La fecha de "actualizada al D de mes de AAAA" del texto, o null si no viene o no es válida. */
    static Date actualizadaAl(String texto) {
        Matcher m = ACTUALIZADA_AL.matcher(texto == null ? "" : texto);
        if (!m.find()) {
            return null;
        }
        String mes = m.group(2).toLowerCase(java.util.Locale.ROOT);
        int numMes = MESES.indexOf("setiembre".equals(mes) ? "septiembre" : mes);
        int dia = Integer.parseInt(m.group(1));
        if (numMes < 0 || dia < 1 || dia > 31) {
            return null;
        }
        Calendar c = Calendar.getInstance();
        c.clear();
        c.setLenient(false);
        c.set(Integer.parseInt(m.group(3)), numMes, dia);
        try {
            return c.getTime();
        } catch (IllegalArgumentException ex) {
            return null; // 31 de noviembre, etc.
        }
    }

    public static Resultado leer(byte[] datos, TipoListaNegra tipo) {
        Resultado r = new Resultado();
        if (datos == null || datos.length == 0) {
            r.error = "El archivo está vacío.";
            return r;
        }
        List<List<String>> registros = registros(decodificar(datos));
        int encabezado = -1;
        for (int i = 0; i < registros.size() && i < 10; i++) {
            List<String> reg = registros.get(i);
            if (reg.size() > tipo.getColumnaRfc() && "RFC".equalsIgnoreCase(reg.get(tipo.getColumnaRfc()).trim())) {
                encabezado = i;
                break;
            }
        }
        if (encabezado < 0) {
            r.error = "No se encontró el encabezado (columna RFC). El archivo no es un listado del SAT.";
            return r;
        }
        for (int i = 0; i < encabezado && r.actualizadoAl == null; i++) {
            r.actualizadoAl = actualizadaAl(String.join(",", registros.get(i)));
        }
        int columnas = registros.get(encabezado).size();
        if (columnas != tipo.getColumnasCsv()) {
            r.error = "El archivo tiene " + columnas + " columnas y la lista " + tipo.getEtiqueta()
                    + " lleva " + tipo.getColumnasCsv() + ". Revise que eligió la lista correcta.";
            return r;
        }
        Map<String, List<Episodio>> porRfc = new LinkedHashMap<>();
        for (int i = encabezado + 1; i < registros.size(); i++) {
            List<String> reg = registros.get(i);
            int fila = i + 1;
            if (vacio(reg)) {
                continue;
            }
            if (reg.size() != columnas) {
                r.errores.add("Registro " + fila + ": trae " + reg.size() + " columnas en lugar de " + columnas + ".");
                continue;
            }
            String rfc = limpiarRfc(reg.get(tipo.getColumnaRfc()));
            if (RFC_NO_PUBLICADO.matcher(rfc).matches() || esRfcGenerico(rfc)) {
                r.sinRfc.add(mapear(tipo, "", reg));
                continue;
            }
            if (!RFC_VALIDO.matcher(rfc).matches()) {
                r.errores.add("Registro " + fila + ": RFC «" + reg.get(tipo.getColumnaRfc()).trim() + "» no tiene formato válido.");
                continue;
            }
            RnGcListaNegraTbl nueva = mapear(tipo, rfc, reg);
            // la columna «No» solo la traen los listados que tienen el RFC en la segunda columna
            String no = tipo.getColumnaRfc() > 0 ? reg.get(0) : "";
            porRfc.computeIfAbsent(rfc, k -> new ArrayList<>()).add(new Episodio(fila, no, nueva));
        }
        for (Map.Entry<String, List<Episodio>> e : porRfc.entrySet()) {
            r.filas.add(elegir(e.getKey(), e.getValue(), r.repetidos));
        }
        return r;
    }

    /** Un renglón del CSV: su número de registro en el archivo, la columna «No» y sus datos. */
    private static final class Episodio {

        final int fila;
        final String no;
        final RnGcListaNegraTbl ln;

        Episodio(int fila, String no, RnGcListaNegraTbl ln) {
            this.fila = fila;
            this.no = no;
            this.ln = ln;
        }
    }

    /**
     * CTR-12.2: de los episodios de un RFC se muestra el del último movimiento; los demás se
     * informan en {@code repetidos} y los que siguen en Presunto o Definitivo se guardan en el
     * elegido como episodios abiertos, del movimiento más nuevo al más viejo.
     */
    private static RnGcListaNegraTbl elegir(String rfc, List<Episodio> episodios, List<String> repetidos) {
        Episodio elegido = episodios.get(0);
        for (Episodio e : episodios) {
            if (masReciente(e.ln, elegido.ln)) {
                elegido = e;
            }
        }
        List<Episodio> otros = new ArrayList<>();
        for (Episodio e : episodios) {
            if (e != elegido) {
                otros.add(e);
                repetidos.add("RFC " + rfc + ": se tomó el registro " + elegido.fila + " (" + elegido.ln.getSituacionContribuyente()
                        + ") en lugar del " + e.fila + " (" + e.ln.getSituacionContribuyente() + ").");
            }
        }
        otros.sort((a, b) -> masReciente(a.ln, b.ln) ? -1 : masReciente(b.ln, a.ln) ? 1 : 0);
        List<EpisodioAbierto> abiertos = new ArrayList<>();
        for (Episodio e : otros) {
            EpisodioAbierto abierto = EpisodioAbierto.de(e.no, e.ln);
            if (abierto != null) {
                abiertos.add(abierto);
            }
        }
        elegido.ln.setEpisodiosAbiertos(EpisodioAbierto.aTexto(abiertos));
        return elegido.ln;
    }

    /**
     * CTR-12.2: entre dos episodios del mismo RFC se muestra el del último movimiento (la fecha
     * más nueva de cualquiera de sus publicaciones, en el SAT o en el DOF). Si empatan, gana el
     * estado más grave.
     */
    static boolean masReciente(RnGcListaNegraTbl a, RnGcListaNegraTbl b) {
        int cmp = Long.compare(ultimoMovimiento(a), ultimoMovimiento(b));
        if (cmp != 0) {
            return cmp > 0;
        }
        return gravedad(a.getSituacionContribuyente()) > gravedad(b.getSituacionContribuyente());
    }

    private static long ultimoMovimiento(RnGcListaNegraTbl ln) {
        long max = 0;
        for (String f : new String[]{ln.getPublicacionSATpresuntos(), ln.getPublicacionDOFpresuntos(),
            ln.getPublicacionSATdesvirtuados(), ln.getPublicacionDOFdesvirtuados(),
            ln.getPublicacionSATdefinitivos(), ln.getPublicacionDOFdefinitivos(),
            ln.getPublicacionSATsentencia(), ln.getPublicacionDOFsentencia()}) {
            max = Math.max(max, fecha(f));
        }
        return max;
    }

    /**
     * Fecha en que el contribuyente entró a la lista: la publicación más antigua de presunción
     * o, si no tiene (69-B Bis, 49 Bis X), la del definitivo. Null si no trae fechas válidas.
     */
    public static java.util.Date fechaEntrada(RnGcListaNegraTbl ln) {
        long min = Long.MAX_VALUE;
        for (String f : new String[]{ln.getPublicacionSATpresuntos(), ln.getPublicacionDOFpresuntos()}) {
            long t = fecha(f);
            if (t > 0 && t < min) {
                min = t;
            }
        }
        if (min == Long.MAX_VALUE) {
            for (String f : new String[]{ln.getPublicacionSATdefinitivos(), ln.getPublicacionDOFdefinitivos()}) {
                long t = fecha(f);
                if (t > 0 && t < min) {
                    min = t;
                }
            }
        }
        if (min == Long.MAX_VALUE) {
            return null;
        }
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.clear();
        cal.set((int) (min / 10000), (int) (min / 100 % 100) - 1, (int) (min % 100));
        return cal.getTime();
    }

    /** dd/mm/aaaa como aaaammdd, 0 si no es fecha. */
    static long fecha(String ddMmAaaa) {
        if (ddMmAaaa == null || !ddMmAaaa.trim().matches("\\d{2}/\\d{2}/\\d{4}")) {
            return 0;
        }
        String[] p = ddMmAaaa.trim().split("/");
        return Long.parseLong(p[2] + p[1] + p[0]);
    }

    private static int gravedad(String situacion) {
        String c = SemaforoListaNegra.color(situacion);
        if (SemaforoListaNegra.ROJO.equals(c)) {
            return 4;
        }
        if (SemaforoListaNegra.AMBAR.equals(c)) {
            return 3;
        }
        if (SemaforoListaNegra.GRIS.equals(c)) {
            return 2;
        }
        return SemaforoListaNegra.VERDE.equals(c) ? 1 : 0;
    }

    /** RFC en mayúsculas y sin espacios (también el espacio duro 0xA0); en un RFC, U+FFFD solo pudo haber sido una "Ñ". */
    public static String limpiarRfc(String rfc) {
        if (rfc == null) {
            return "";
        }
        return rfc.replace('�', 'Ñ').replaceAll("[\\s\u00A0]+", "").toUpperCase();
    }

    private static RnGcListaNegraTbl mapear(TipoListaNegra tipo, String rfc, List<String> c) {
        switch (tipo) {
            case LISTA_69B:
                return mapear69B(rfc, c);
            case LISTA_69_FIRMES:
            case LISTA_69_EXIGIBLES:
            case LISTA_69_NO_LOCALIZADOS:
            case LISTA_69_SENTENCIAS:
                return mapear69(rfc, c);
            default:
                return mapear69BBis(rfc, c);
        }
    }

    /**
     * Artículo 69: RFC, razón social, tipo de persona, supuesto, fecha de primera publicación y
     * entidad. El supuesto («FIRMES») es la situación y la fecha de primera publicación se guarda
     * como publicación del SAT.
     */
    private static RnGcListaNegraTbl mapear69(String rfc, List<String> c) {
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc(rfc);
        ln.setNombreContribuyente(texto(c.get(1)));
        ln.setSituacionContribuyente(texto(c.get(3)));
        ln.setPublicacionSATdefinitivos(texto(c.get(4)));
        return ln;
    }

    private static RnGcListaNegraTbl mapear69B(String rfc, List<String> c) {
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc(rfc);
        ln.setNombreContribuyente(texto(c.get(2)));
        ln.setSituacionContribuyente(texto(c.get(3)));
        ln.setNumeroFechaOficioGlobalPresuncionSAT(texto(c.get(4)));
        ln.setPublicacionSATpresuntos(texto(c.get(5)));
        ln.setNumeroFechaOficioGlobalPresuncionDOF(texto(c.get(6)));
        ln.setPublicacionDOFpresuntos(texto(c.get(7)));
        ln.setNumeroFechaOficioGlobalDesvirtuadoSAT(texto(c.get(8)));
        ln.setPublicacionSATdesvirtuados(texto(c.get(9)));
        ln.setNumeroFechaOficioGlobalDesvirtuadoDOF(texto(c.get(10)));
        ln.setPublicacionDOFdesvirtuados(texto(c.get(11)));
        ln.setNumeroFechaOficioGlobalDefinitivoSAT(texto(c.get(12)));
        ln.setPublicacionSATdefinitivos(texto(c.get(13)));
        ln.setNumeroFechaOficioGlobalDefinitivoDOF(texto(c.get(14)));
        ln.setPublicacionDOFdefinitivos(texto(c.get(15)));
        ln.setNumeroFechaOficioGlobalSentenciaSAT(texto(c.get(16)));
        ln.setPublicacionSATsentencia(texto(c.get(17)));
        ln.setNumeroFechaOficioGlobalSentenciaDOF(texto(c.get(18)));
        ln.setPublicacionDOFsentencia(texto(c.get(19)));
        return ln;
    }

    /** El 69-B Bis solo tiene las etapas de definitivo y sentencia favorable. */
    private static RnGcListaNegraTbl mapear69BBis(String rfc, List<String> c) {
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc(rfc);
        ln.setNombreContribuyente(texto(c.get(2)));
        ln.setSituacionContribuyente(texto(c.get(3)));
        ln.setNumeroFechaOficioGlobalDefinitivoSAT(texto(c.get(4)));
        ln.setPublicacionSATdefinitivos(texto(c.get(5)));
        ln.setNumeroFechaOficioGlobalDefinitivoDOF(texto(c.get(6)));
        ln.setPublicacionDOFdefinitivos(texto(c.get(7)));
        ln.setNumeroFechaOficioGlobalSentenciaSAT(texto(c.get(8)));
        ln.setPublicacionSATsentencia(texto(c.get(9)));
        ln.setNumeroFechaOficioGlobalSentenciaDOF(texto(c.get(10)));
        ln.setPublicacionDOFsentencia(texto(c.get(11)));
        return ln;
    }

    private static String texto(String valor) {
        if (valor == null) {
            return null;
        }
        String t = valor.replaceAll("\\s+", " ").trim();
        return t.isEmpty() ? null : t;
    }

    private static boolean vacio(List<String> reg) {
        for (String v : reg) {
            if (v != null && !v.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** UTF-8 si los bytes son UTF-8 válido; si no, Windows-1252. Quita el BOM. */
    public static String decodificar(byte[] datos) {
        String texto;
        try {
            texto = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(datos)).toString();
        } catch (CharacterCodingException ex) {
            texto = new String(datos, Charset.forName("windows-1252"));
        }
        if (!texto.isEmpty() && texto.charAt(0) == '﻿') {
            texto = texto.substring(1);
        }
        return texto;
    }

    /** Registros RFC 4180: los campos entre comillas pueden traer comas, "" y saltos de línea. */
    public static List<List<String>> registros(String texto) {
        List<List<String>> salida = new ArrayList<>();
        List<String> actual = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean comillas = false;
        boolean hayDatos = false;
        int n = texto.length();
        for (int i = 0; i < n; i++) {
            char ch = texto.charAt(i);
            if (comillas) {
                if (ch == '"') {
                    if (i + 1 < n && texto.charAt(i + 1) == '"') {
                        campo.append('"');
                        i++;
                    } else {
                        comillas = false;
                    }
                } else {
                    campo.append(ch);
                }
                continue;
            }
            if (ch == '"') {
                comillas = true;
                hayDatos = true;
            } else if (ch == ',') {
                actual.add(campo.toString());
                campo.setLength(0);
                hayDatos = true;
            } else if (ch == '\r' || ch == '\n') {
                if (ch == '\r' && i + 1 < n && texto.charAt(i + 1) == '\n') {
                    i++;
                }
                if (hayDatos || campo.length() > 0) {
                    actual.add(campo.toString());
                    salida.add(actual);
                }
                actual = new ArrayList<>();
                campo.setLength(0);
                hayDatos = false;
            } else {
                campo.append(ch);
                hayDatos = true;
            }
        }
        if (hayDatos || campo.length() > 0) {
            actual.add(campo.toString());
            salida.add(actual);
        }
        return salida;
    }
}
