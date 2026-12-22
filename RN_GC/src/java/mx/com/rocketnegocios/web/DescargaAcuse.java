package mx.com.rocketnegocios.web;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.faces.context.FacesContext;
import mx.com.rocketnegocios.beans.RnGcAcusesCancelacionTblFacade;
import mx.com.rocketnegocios.beans.RnGcImagenesTblFacade;
import mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl;
import mx.com.rocketnegocios.entities.RnGcCfdisTbl;
import mx.com.rocketnegocios.entities.RnGcImagenesTbl;
import mx.com.rocketnegocios.util.AcuseCancelacionPdf;
import mx.com.rocketnegocios.util.CancelacionCfdi;
import mx.com.rocketnegocios.web.util.JsfUtil;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;

/** Acuse de cancelación en XML y en PDF para las pantallas de facturas, pagos y nómina. */
final class DescargaAcuse {

    private static final Logger LOG = Logger.getLogger(DescargaAcuse.class.getName());

    private DescargaAcuse() {
    }

    /**
     * Acuse guardado del CFDI. Si no llegó al cancelar, se pide al PAC (sin costo) y se guarda.
     *
     * @return el acuse con su XML, o {@code null} después de avisar en pantalla
     */
    static RnGcAcusesCancelacionTbl obtener(RnGcAcusesCancelacionTblFacade facade, RnGcCfdisTbl cfdi, String rfcEmisor,
            int usuarioId) {
        RnGcAcusesCancelacionTbl acuse = facade.obtenerPorCfdi(cfdi);
        if (acuse != null && acuse.getAcuseXml() != null) {
            return acuse;
        }
        if (cfdi == null || !"Cancelado".equals(cfdi.getEstatus())) {
            JsfUtil.addErrorMessage("El CFDI no tiene acuse de cancelación guardado.");
            return null;
        }
        String xml = CancelacionCfdi.recuperarAcuse(rfcEmisor, cfdi.getUuid());
        if (xml == null) {
            JsfUtil.addErrorMessage(CancelacionCfdi.SIN_ACUSE);
            return null;
        }
        guardar(facade, cfdi, "", null, null, null, xml, usuarioId);
        if (acuse == null) {
            acuse = new RnGcAcusesCancelacionTbl();
        }
        acuse.setAcuseXml(xml.getBytes(StandardCharsets.UTF_8));
        return acuse;
    }

    /** Guarda la solicitud o el acuse. Si falla solo se avisa: la cancelación ya quedó en el PAC. */
    static void guardar(RnGcAcusesCancelacionTblFacade facade, RnGcCfdisTbl cfdi, String motivo, String folio, String codigo,
            String numeroCertificado, String xml, int usuarioId) {
        try {
            facade.guardar(cfdi, motivo, folio, codigo, numeroCertificado, xml, usuarioId);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se guardó el acuse de cancelación de " + cfdi.getUuid(), ex);
            JsfUtil.addErrorMessage("El PAC recibió la cancelación, pero no se guardaron los datos de su acuse.");
        }
    }

    /** PDF del acuse, o {@code null} si no se pudo generar; el XML sigue disponible. */
    static byte[] pdf(RnGcAcusesCancelacionTbl acuse, RnGcCfdisTbl cfdi, RnGcImagenesTblFacade imagenes) {
        try (InputStream jasper = FacesContext.getCurrentInstance().getExternalContext()
                .getResourceAsStream("/resources/Reports/acuseCancelacionSat.jasper")) {
            RnGcImagenesTbl logo = cfdi.getRfcEmisor() == null ? null : imagenes.obtenerImagenPorRFC(cfdi.getRfcEmisor());
            if (logo == null) {
                logo = imagenes.obtenerImagenPorRFC("ADMINISTRADOR");
            }
            return AcuseCancelacionPdf.generar(acuse, cfdi, logo == null ? null : logo.getFoto(), jasper);
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "No se generó el PDF del acuse de " + cfdi.getUuid(), ex);
            return null;
        }
    }

    static StreamedContent archivoPdf(RnGcAcusesCancelacionTbl acuse, RnGcCfdisTbl cfdi, RnGcImagenesTblFacade imagenes) {
        byte[] pdf = pdf(acuse, cfdi, imagenes);
        if (pdf == null) {
            JsfUtil.addErrorMessage("No se pudo generar el PDF del acuse. Descargue el XML.");
            return null;
        }
        return new DefaultStreamedContent(new ByteArrayInputStream(pdf), "application/pdf",
                CancelacionCfdi.nombreArchivoAcusePdf(cfdi.getUuid()));
    }

    static StreamedContent archivoXml(RnGcAcusesCancelacionTbl acuse, RnGcCfdisTbl cfdi) {
        return new DefaultStreamedContent(new ByteArrayInputStream(acuse.getAcuseXml()), "application/xml",
                CancelacionCfdi.nombreArchivoAcuse(cfdi.getUuid()));
    }
}
