package mx.com.rocketnegocios.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reglas de la cancelación de CFDI de nómina con {@code cancelacion40}.
 *
 * <p>Motivos válidos para nómina (guía de llenado del SAT, pregunta 24): 01 con
 * el UUID que sustituye, 02 y 03. El 04 es solo para la factura global.</p>
 *
 * <p>Respuesta del PAC (manual SeFactura v4): si la cancelación procede llega
 * el acuse ({@code ACUSE: <?xml ...><acuse>...<EstatusUUID>201</EstatusUUID>}).
 * En cualquier otro caso llega un código con su descripción.</p>
 */
public final class CancelacionCfdi {

    /** Texto que {@code estatusCfdi} ya reconoce como recibo cancelado. */
    public static final String RESPUESTA_CANCELADO = "UUID CANCELADO CORRECTAMENTE";

    private static final Pattern FORMATO_UUID = Pattern.compile(
            "[0-9A-F]{8}-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{12}");
    private static final Pattern ESTATUS_UUID = Pattern.compile("<(?:\\w+:)?EstatusUUID>\\s*(\\d{3})\\s*<");
    private static final Pattern CODIGO_INICIAL = Pattern.compile("^\\s*(\\d{3})\\b");
    private static final String PREFIJO_ACUSE = "ACUSE:";

    private CancelacionCfdi() {
    }

    /**
     * Revisa el motivo y el folio de sustitución antes de llamar al PAC.
     *
     * @return el mensaje para el usuario, o {@code null} si se puede cancelar
     */
    public static String validarMotivo(String motivo, String folioSustitucion, String uuidCancelado) {
        if (!"01".equals(motivo) && !"02".equals(motivo) && !"03".equals(motivo)) {
            return "Seleccione el motivo de cancelación: 01, 02 o 03.";
        }
        String folio = normalizarUuid(folioSustitucion);
        if ("01".equals(motivo)) {
            if (folio.isEmpty()) {
                return "Con el motivo 01 se requiere el UUID del recibo que sustituye.";
            }
            if (!FORMATO_UUID.matcher(folio).matches()) {
                return "El UUID que sustituye no tiene el formato correcto.";
            }
            if (folio.equals(normalizarUuid(uuidCancelado))) {
                return "El UUID que sustituye debe ser distinto del recibo que se cancela.";
            }
        } else if (!folio.isEmpty()) {
            return "Con el motivo " + motivo + " no se indica UUID que sustituye.";
        }
        return null;
    }

    /** Folio de sustitución que se manda al PAC: el UUID normalizado con 01, vacío con 02 y 03. */
    public static String folioParaEnviar(String motivo, String folioSustitucion) {
        return "01".equals(motivo) ? normalizarUuid(folioSustitucion) : "";
    }

    /** Interpreta la cadena que regresa {@code cancelacion40}. */
    public static Resultado interpretar(String respuesta) {
        if (respuesta == null || respuesta.trim().isEmpty()) {
            return new Resultado(false, false, null, null, "El PAC no regresó respuesta; el recibo no se canceló.");
        }
        String texto = quitarCdata(respuesta.trim());
        if (texto.startsWith(PREFIJO_ACUSE)) {
            String acuse = texto.substring(PREFIJO_ACUSE.length()).trim();
            Matcher m = ESTATUS_UUID.matcher(acuse);
            String codigo = m.find() ? m.group(1) : null;
            if ("201".equals(codigo)) {
                return new Resultado(true, true, codigo, acuse, "Recibo cancelado en el SAT.");
            }
            if ("202".equals(codigo)) {
                return new Resultado(true, false, codigo, null, "El recibo ya estaba cancelado en el SAT.");
            }
            return new Resultado(false, false, codigo, null,
                    "No se canceló el recibo. Estatus del SAT: " + (codigo == null ? "sin código" : codigo) + ".");
        }
        Matcher m = CODIGO_INICIAL.matcher(texto);
        String codigo = m.find() ? m.group(1) : null;
        if ("202".equals(codigo)) {
            return new Resultado(true, false, codigo, null, "El recibo ya estaba cancelado en el SAT.");
        }
        return new Resultado(false, false, codigo, null, "No se canceló el recibo. Respuesta del PAC: " + texto);
    }

    /** Nombre del archivo del acuse que se descarga o se adjunta: {@code AcuseCancelacion_<UUID>.xml}. */
    public static String nombreArchivoAcuse(String uuid) {
        return "AcuseCancelacion_" + normalizarUuid(uuid) + ".xml";
    }

    /** Asunto del correo con el acuse de cancelación de un recibo de nómina. */
    public static String asuntoCorreoAcuse(String nombreNomina) {
        return "Cancelación del recibo de nómina: " + (nombreNomina == null ? "" : nombreNomina);
    }

    /** Texto del correo con el acuse: nómina, UUID cancelado y motivo con su descripción del SAT. */
    public static String textoCorreoAcuse(String nombreNomina, String uuid, String motivo) {
        return "Se canceló el recibo de nómina " + (nombreNomina == null ? "" : nombreNomina) + ".\n"
                + "UUID cancelado: " + normalizarUuid(uuid) + "\n"
                + "Motivo: " + descripcionMotivo(motivo) + "\n\n"
                + "Se adjunta el acuse de cancelación del SAT.";
    }

    private static String descripcionMotivo(String motivo) {
        if ("01".equals(motivo)) {
            return "01 - Comprobante emitido con errores con relación";
        }
        if ("02".equals(motivo)) {
            return "02 - Comprobante emitido con errores sin relación";
        }
        if ("03".equals(motivo)) {
            return "03 - No se llevó a cabo la operación";
        }
        return motivo == null ? "" : motivo;
    }

    /**
     * Mensaje para el usuario cuando la llamada al PAC falla. Algunas excepciones (por ejemplo,
     * cuando no se puede conectar con el servicio) no traen mensaje; entonces no se muestra «null».
     */
    public static String mensajeFalla(Exception ex) {
        String detalle = ex == null ? null : ex.getLocalizedMessage();
        if (detalle == null || detalle.trim().isEmpty() || "null".equals(detalle.trim())) {
            return "No se pudo cancelar el recibo: no hubo respuesta del PAC. El recibo no se canceló; intente más tarde.";
        }
        return "No se pudo cancelar el recibo: " + detalle.trim() + ". El recibo no se canceló.";
    }

    private static String quitarCdata(String texto) {
        if (texto.startsWith("<![CDATA[") && texto.endsWith("]]>")) {
            return texto.substring("<![CDATA[".length(), texto.length() - "]]>".length()).trim();
        }
        return texto;
    }

    private static String normalizarUuid(String uuid) {
        return uuid == null ? "" : uuid.trim().toUpperCase();
    }

    /** Lo que se hace con el CFDI y los timbres según la respuesta del PAC. */
    public static final class Resultado {

        private final boolean cancelado;
        private final boolean descontarTimbre;
        private final String codigo;
        private final String acuseXml;
        private final String mensaje;

        Resultado(boolean cancelado, boolean descontarTimbre, String codigo, String acuseXml, String mensaje) {
            this.cancelado = cancelado;
            this.descontarTimbre = descontarTimbre;
            this.codigo = codigo;
            this.acuseXml = acuseXml;
            this.mensaje = mensaje;
        }

        /** {@code true} con 201 y 202: el CFDI queda cancelado en el sistema. */
        public boolean isCancelado() {
            return cancelado;
        }

        /** {@code true} solo con 201: hubo una cancelación nueva. */
        public boolean isDescontarTimbre() {
            return descontarTimbre;
        }

        /** Código del SAT o del PAC; {@code null} si la respuesta no trae uno. */
        public String getCodigo() {
            return codigo;
        }

        /** XML del acuse del SAT, solo con 201. */
        public String getAcuseXml() {
            return acuseXml;
        }

        /** Mensaje para el usuario. */
        public String getMensaje() {
            return mensaje;
        }
    }
}
