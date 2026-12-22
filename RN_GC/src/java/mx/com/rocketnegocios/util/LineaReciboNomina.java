package mx.com.rocketnegocios.util;

import java.util.Date;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesTbl;

/** Líneas (percepciones, deducciones, otros pagos e incapacidades) del recibo de nómina. */
public final class LineaReciboNomina {

    private LineaReciboNomina() {
    }

    /**
     * Copia completa de una línea para otro recibo (Duplicar Nómina). Sin {@code tipoRegistro} el
     * XML no la toma y sin {@code tipoOtroPagoId} se pierde el otro pago (por ejemplo el subsidio).
     */
    public static RnGcNomSolicitudesLineasTbl copiar(RnGcNomSolicitudesLineasTbl original, int solicitudTrabajadorId, int usuarioId) {
        RnGcNomSolicitudesLineasTbl nueva = new RnGcNomSolicitudesLineasTbl();
        nueva.setSolicitudTrabajadorId(solicitudTrabajadorId);
        nueva.setTipoRegistro(original.getTipoRegistro());
        nueva.setTipoClave(original.getTipoClave());
        nueva.setTipoConcepto(original.getTipoConcepto());
        nueva.setTotalGravado(original.getTotalGravado());
        nueva.setTotalExento(original.getTotalExento());
        nueva.setDiasIncapacidad(original.getDiasIncapacidad());
        nueva.setDiasHorasExtra(original.getDiasHorasExtra());
        nueva.setHorasExtra(original.getHorasExtra());
        nueva.setTipoHorasId(original.getTipoHorasId());
        nueva.setPercepcionId(original.getPercepcionId());
        nueva.setDeduccionId(original.getDeduccionId());
        nueva.setTipoIncapacidadId(original.getTipoIncapacidadId());
        nueva.setTipoOtroPagoId(original.getTipoOtroPagoId());
        Date ahora = new Date();
        nueva.setCreadoPor(usuarioId);
        nueva.setFechaCreacion(ahora);
        nueva.setUltimaActualizacionPor(usuarioId);
        nueva.setUltimaFechaActualizacion(ahora);
        return nueva;
    }

    /**
     * Datos patronales de la solicitud que se copian al duplicar: {@code rfc} es el registro
     * patronal que se escribe en nomina12:Emisor/@RegistroPatronal.
     */
    public static void copiarRegistroPatronal(RnGcNomSolicitudesTbl original, RnGcNomSolicitudesTbl nueva) {
        nueva.setRegistroPatronal(original.getRegistroPatronal());
        nueva.setRfc(original.getRfc());
    }
}
