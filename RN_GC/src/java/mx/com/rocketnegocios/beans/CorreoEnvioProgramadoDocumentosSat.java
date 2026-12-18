package mx.com.rocketnegocios.beans;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcDocumentosSatJobTbl;

/**
 * Asunto, texto y nombre de los adjuntos de los correos del envío programado de
 * la Constancia y la Opinión. El aviso de privacidad lo agrega {@link ServicioCorreo}.
 */
public final class CorreoEnvioProgramadoDocumentosSat {

    private static final String COMO_CAMBIAR = "Puedes cambiar el día, la hora o desactivar este envío en Documentos Fiscales.";

    private CorreoEnvioProgramadoDocumentosSat() {
    }

    /** Por ejemplo, «el día 2 de cada mes a las 09:00». */
    public static String describirProgramacion(int dia, int hora) {
        return String.format("el día %d de cada mes a las %02d:00", dia, hora);
    }

    public static String asuntoDocumentos(List<String> tipos) {
        return "Tus documentos del SAT: " + nombres(tipos);
    }

    public static String textoDocumentos(List<String> tipos, int dia, int hora) {
        return "Hola:\n\n"
                + "Te enviamos en archivo adjunto tu " + nombres(tipos) + ", generada" + (tipos.size() > 1 ? "s" : "")
                + " desde el portal del SAT.\n\n"
                + "Este envío está programado " + describirProgramacion(dia, hora) + ". " + COMO_CAMBIAR;
    }

    /** Asunto del aviso de algo que el usuario debe arreglar para recibir sus documentos. */
    public static String asuntoArreglo(List<RnGcDocumentosSatJobTbl> porArreglar) {
        return "Revisa esto para recibir tu " + nombres(tipos(porArreglar)) + " del SAT";
    }

    public static String textoArreglo(List<RnGcDocumentosSatJobTbl> porArreglar, int dia, int hora) {
        StringBuilder texto = new StringBuilder("Hola:\n\nPara tu envío programado ")
                .append(describirProgramacion(dia, hora))
                .append(" necesitamos que revises lo siguiente:\n\n");
        for (RnGcDocumentosSatJobTbl trabajo : porArreglar) {
            String motivo = trabajo.getMensaje() == null || trabajo.getMensaje().trim().isEmpty()
                    ? EjecutorLotesDocumentosSat.MENSAJE_ERROR_GENERICO : trabajo.getMensaje();
            texto.append("- ").append(trabajo.getNombreDocumento()).append(": ").append(motivo).append('\n');
        }
        texto.append("\nEn cuanto lo resuelvas te lo enviaremos solo: seguiremos intentando una vez al día. ")
                .append(COMO_CAMBIAR);
        return texto.toString();
    }

    /** Nombre del PDF adjunto, sin acentos para que lo abra cualquier cliente de correo. */
    public static String nombreArchivo(String tipo, LocalDate fecha) {
        String base = RnGcDocumentosSatJobTbl.TIPO_OPINION.equals(tipo)
                ? "Opinion-de-cumplimiento" : "Constancia-de-situacion-fiscal";
        return base + "-" + fecha + ".pdf";
    }

    private static List<String> tipos(List<RnGcDocumentosSatJobTbl> trabajos) {
        List<String> tipos = new ArrayList<>();
        for (RnGcDocumentosSatJobTbl trabajo : trabajos) {
            tipos.add(trabajo.getTipo());
        }
        return tipos;
    }

    /** Nombres de los documentos para un texto: «Constancia de situación fiscal y Opinión de cumplimiento». */
    static String nombres(List<String> tipos) {
        List<String> nombres = new ArrayList<>();
        for (String tipo : tipos) {
            nombres.add(RnGcDocumentosSatJobTbl.nombreDocumento(tipo));
        }
        if (nombres.size() <= 1) {
            return String.join("", nombres);
        }
        return String.join(", ", nombres.subList(0, nombres.size() - 1)) + " y " + nombres.get(nombres.size() - 1);
    }
}
