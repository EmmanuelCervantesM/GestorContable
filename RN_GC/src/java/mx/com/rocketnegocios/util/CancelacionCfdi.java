package mx.com.rocketnegocios.util;

import java.util.logging.Level;
import java.util.logging.Logger;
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

    /** Aviso cuando el CFDI quedó cancelado y el PAC todavía no entrega su acuse. */
    public static final String SIN_ACUSE = "El CFDI está cancelado, pero el PAC todavía no entrega el acuse del SAT. "
            + "Intente más tarde con «Descargar acuse de cancelación».";

    static final String RFC_PUBLICO_GENERAL = "XAXX010101000";

    private static final Pattern FORMATO_UUID = Pattern.compile(
            "[0-9A-F]{8}-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{12}");
    private static final Pattern ESTATUS_UUID = Pattern.compile("<(?:\\w+:)?EstatusUUID>\\s*(\\d{3})\\s*<");
    private static final Pattern CODIGO_INICIAL = Pattern.compile("^\\s*(?:\\d{4}\\s*-\\s*)?(\\d{3})\\b"); // SeFactura antepone «3004 - »
    private static final Pattern ACUSE = Pattern.compile("<(?:\\w+:)?Acuse[\\s>]", Pattern.CASE_INSENSITIVE);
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

    /**
     * Revisa el motivo y el folio que sustituye al cancelar una factura o un pago. El 04 solo aplica a la
     * factura global, la que va a {@value #RFC_PUBLICO_GENERAL} (esquema de cancelación del SAT, ejemplo del
     * motivo 04); con otro CFDI el PAC contesta «No se puede hacer conexion al SAT». Un folio que quedó de una captura anterior no estorba con 02, 03 y 04: no se manda.
     *
     * @return el mensaje para el usuario, o {@code null} si se puede cancelar
     */
    public static String validarFactura(String motivo, String folioSustitucion, String uuidCancelado, String rfcReceptor) {
        if (motivo == null || !motivo.matches("0[1-4]")) {
            return "Seleccione el motivo de cancelación.";
        }
        if ("04".equals(motivo) && !RFC_PUBLICO_GENERAL.equalsIgnoreCase(rfcReceptor == null ? "" : rfcReceptor.trim())) {
            return "El motivo 04 solo aplica a la factura global (" + RFC_PUBLICO_GENERAL + "). Use 02 si el CFDI tiene errores "
                    + "o 03 si la operación no se llevó a cabo.";
        }
        if (!"01".equals(motivo)) {
            return null;
        }
        String folio = normalizarUuid(folioSustitucion);
        if (folio.isEmpty()) {
            return "Con el motivo 01 se requiere el UUID del CFDI que sustituye: búsquelo y selecciónelo de la lista.";
        }
        if (!FORMATO_UUID.matcher(folio).matches()) {
            return "El UUID que sustituye no tiene el formato correcto.";
        }
        if (folio.equals(normalizarUuid(uuidCancelado))) {
            return "El UUID que sustituye debe ser distinto del CFDI que se cancela.";
        }
        return null;
    }

    /**
     * Estatus con que queda una factura o un pago según la respuesta de {@code cancelacion40}:
     * «Cancelado» con el acuse 201 o el código 202, «En proceso» con 801 (espera al receptor), o
     * {@code null} si no se canceló. También reconoce los textos que el PAC mandaba antes.
     */
    public static String estatusFactura(String respuesta) {
        if (respuesta == null) {
            return null;
        }
        if (respuesta.contains(RESPUESTA_CANCELADO) || interpretar(respuesta).isCancelado()) {
            return "Cancelado";
        }
        return respuesta.toLowerCase().contains("en proceso") ? "En proceso" : null;
    }

    /** Folio de sustitución que se manda al PAC: el UUID normalizado con 01, vacío con 02 y 03. */
    public static String folioParaEnviar(String motivo, String folioSustitucion) {
        return "01".equals(motivo) ? normalizarUuid(folioSustitucion) : "";
    }

    /** La consulta del SAT da el estado «Vigente», «Cancelado» o «No Encontrado». */
    public static boolean canceladoSegunConsulta(String estado) {
        return estado != null && "cancelado".equalsIgnoreCase(estado.trim());
    }

    /** SeFactura pide esperar 60 segundos después de cancelar y consultar como máximo una vez por minuto. */
    static final long ESPERA_CONSULTA_MS = 60_000L;

    /**
     * Segundos que faltan para poder consultar otra vez el estatus; 0 si ya se puede. Repetir la consulta
     * de inmediato hace que el PAC la vuelva a cobrar.
     */
    public static long segundosParaConsultar(java.util.Date ultimaConsulta, java.util.Date ahora) {
        if (ultimaConsulta == null) {
            return 0;
        }
        long pasaron = ahora.getTime() - ultimaConsulta.getTime();
        return pasaron < 0 || pasaron >= ESPERA_CONSULTA_MS ? 0 : (ESPERA_CONSULTA_MS - pasaron + 999) / 1000;
    }

    /**
     * Cambia el estatus y dice si toca regresar el saldo de las facturas que cubría el pago. Mientras el
     * receptor no acepta, el CFDI sigue vigente (esquema de cancelación del SAT, pasos 5 a 7): el saldo se
     * regresa una sola vez, cuando queda «Cancelado».
     */
    public static boolean cambiarEstatus(mx.com.rocketnegocios.entities.RnGcCfdisTbl cfdi, String nuevo) {
        String anterior = cfdi.getEstatus();
        cfdi.setEstatus(nuevo);
        if (!"P".equals(cfdi.getTipoComprobante())) {
            return false;
        }
        boolean porRegresar = cfdi.isSaldoPorRegresar()
                || !"En proceso".equals(anterior) && !"Cancelado".equals(anterior);
        cfdi.setSaldoPorRegresar("En proceso".equals(nuevo) && porRegresar);
        return "Cancelado".equals(nuevo) && porRegresar;
    }

    /**
     * El receptor no aceptó la cancelación y el CFDI sigue vigente. «Plazo vencido» por sí solo no lo dice:
     * el SAT lo da con el CFDI vigente (preguntas frecuentes de cancelación, 15) y también con el CFDI
     * cancelado porque el receptor no contestó a tiempo. Manda el estado del CFDI.
     */
    public static boolean rechazadaSegunConsulta(String estado, String estatusCancelacion) {
        if (estado == null || !"vigente".equalsIgnoreCase(estado.trim()) || estatusCancelacion == null) {
            return false;
        }
        String estatus = estatusCancelacion.trim().toLowerCase();
        return estatus.contains("rechazada") || estatus.contains("plazo vencido");
    }

    /** Texto sin espacios sobrantes y con el largo de la columna; {@code null} si viene vacío. */
    public static String recortar(String texto, int largo) {
        String limpio = texto == null ? "" : texto.trim();
        return limpio.isEmpty() ? null : limpio.substring(0, Math.min(limpio.length(), largo));
    }

    /** Lo que se le muestra al usuario cuando la consulta todavía no da el CFDI por cancelado. */
    public static String mensajeConsulta(String uuid, String codigo, String estado, String estatusCancelacion) {
        StringBuilder mensaje = new StringBuilder("El CFDI ").append(uuid).append(" sigue sin cancelarse. Estado en el SAT: ")
                .append(estado == null || estado.trim().isEmpty() ? "sin respuesta" : estado.trim());
        if (estatusCancelacion != null && !estatusCancelacion.trim().isEmpty()) {
            mensaje.append("; cancelación: ").append(estatusCancelacion.trim());
        }
        if (codigo != null && !codigo.trim().isEmpty()) {
            mensaje.append(" (").append(codigo.trim()).append(")");
        }
        return mensaje.append(".").toString();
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
        if ("801".equals(codigo)) {
            return new Resultado(false, false, codigo, null, "El SAT recibió la solicitud y la cancelación está en proceso; "
                    + "vuelva a cancelar en unos minutos para confirmarla. Respuesta del PAC: " + texto);
        }
        return new Resultado(false, false, codigo, null, "No se canceló el recibo. Respuesta del PAC: " + texto);
    }

    /** XML del acuse sin el prefijo {@code ACUSE:} ni CDATA; {@code null} si el texto no es un acuse del SAT. */
    static String limpiarAcuse(String texto) {
        if (texto == null) {
            return null;
        }
        String acuse = quitarCdata(texto.trim());
        if (acuse.startsWith(PREFIJO_ACUSE)) {
            acuse = acuse.substring(PREFIJO_ACUSE.length()).trim();
        }
        return acuse.startsWith("<") && ACUSE.matcher(acuse).find() ? acuse : null;
    }

    /**
     * Pide al PAC (o al simulado) el acuse de un CFDI que ya está cancelado pero cuya respuesta no lo
     * trajo: el SAT dejó la solicitud en proceso (801) y después contestó que ya estaba cancelado (202).
     * No tiene costo. Si el PAC falla no lanza excepción: la cancelación ya es válida sin el acuse.
     *
     * @return el XML del acuse, o {@code null} si todavía no se puede obtener
     */
    public static String recuperarAcuse(String rfcEmisor, String uuid) {
        try {
            return PacSimulado.activo() ? PacSimulado.obtenerAcuse(rfcEmisor, uuid)
                    : ClienteSoapSefactura.obtenerAcuse(ConfigPac.url(), ConfigPac.usuario(), ConfigPac.clave(), rfcEmisor, uuid);
        } catch (Exception ex) {
            Logger.getLogger(CancelacionCfdi.class.getName()).log(Level.WARNING,
                    "No se pudo recuperar el acuse de cancelación de " + uuid, ex);
            return null;
        }
    }

    /** Nombre del archivo del acuse que se descarga o se adjunta: {@code AcuseCancelacion_<UUID>.xml}. */
    public static String nombreArchivoAcuse(String uuid) {
        return "AcuseCancelacion_" + normalizarUuid(uuid) + ".xml";
    }

    /** Nombre del PDF del acuse: {@code AcuseCancelacion_<UUID>.pdf}. */
    public static String nombreArchivoAcusePdf(String uuid) {
        return "AcuseCancelacion_" + normalizarUuid(uuid) + ".pdf";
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

    static String descripcionMotivo(String motivo) {
        if ("01".equals(motivo)) {
            return "01 - Comprobante emitido con errores con relación";
        }
        if ("02".equals(motivo)) {
            return "02 - Comprobante emitido con errores sin relación";
        }
        if ("03".equals(motivo)) {
            return "03 - No se llevó a cabo la operación";
        }
        if ("04".equals(motivo)) {
            return "04 - Operación nominativa relacionada en la factura global";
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

    static boolean esUuid(String uuid) {
        return FORMATO_UUID.matcher(normalizarUuid(uuid)).matches();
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
