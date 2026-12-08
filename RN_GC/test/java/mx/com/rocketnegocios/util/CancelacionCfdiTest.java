package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/** Cancelación de nómina con cancelacion40: motivo, folio de sustitución y respuesta del PAC. */
public class CancelacionCfdiTest {

    private static final String UUID = "3ACB2114-7DBF-46CA-A72B-AB649C878D98";
    private static final String UUID_NUEVO = "5B401380-1781-4784-971B-28045DC3F76B";

    private static final String ACUSE_201 = "ACUSE: <?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<acuse xmlns=\"http://cancelacfd.sat.gob.mx\" RfcEmisor=\"EWE1709045U0\" Fecha=\"2022-02-11T12:17:47.928924\">"
            + "<Folios><UUID>" + UUID + "</UUID><EstatusUUID>201</EstatusUUID></Folios></acuse>";

    // S1: solo 01, 02 o 03; el 04 es de factura global.
    @Test
    public void s1SoloSeAceptanLosMotivos01_02y03() {
        assertNull(CancelacionCfdi.validarMotivo("02", null, UUID));
        assertNull(CancelacionCfdi.validarMotivo("03", "", UUID));
        assertNull(CancelacionCfdi.validarMotivo("01", UUID_NUEVO, UUID));
        assertNotNull(CancelacionCfdi.validarMotivo("04", null, UUID));
        assertNotNull(CancelacionCfdi.validarMotivo(null, null, UUID));
        assertNotNull(CancelacionCfdi.validarMotivo("", null, UUID));
        assertNotNull(CancelacionCfdi.validarMotivo("1", null, UUID));
    }

    // S2: con 01 el folio es obligatorio, con formato de UUID y distinto del que se cancela.
    @Test
    public void s2ElMotivo01ExigeUnFolioDeSustitucionValido() {
        assertNotNull(CancelacionCfdi.validarMotivo("01", null, UUID));
        assertNotNull(CancelacionCfdi.validarMotivo("01", "  ", UUID));
        assertNotNull(CancelacionCfdi.validarMotivo("01", "no-es-uuid", UUID));
        assertNotNull(CancelacionCfdi.validarMotivo("01", UUID.toLowerCase(), UUID));
        assertNull(CancelacionCfdi.validarMotivo("01", " " + UUID_NUEVO.toLowerCase() + " ", UUID));
    }

    // S2: con 02 o 03 no se manda folio (PAC 209).
    @Test
    public void s2Con02o03NoSeAceptaFolio() {
        assertNotNull(CancelacionCfdi.validarMotivo("02", UUID_NUEVO, UUID));
        assertNotNull(CancelacionCfdi.validarMotivo("03", UUID_NUEVO, UUID));
        assertEquals(CancelacionCfdi.folioParaEnviar("02", UUID_NUEVO), "");
        assertEquals(CancelacionCfdi.folioParaEnviar("01", " " + UUID_NUEVO.toLowerCase()), UUID_NUEVO);
    }

    // S4 y S6: el acuse con 201 es una cancelación, se descuenta el timbre y se guarda el acuse.
    @Test
    public void s4ElAcuseCon201EsCancelado() {
        CancelacionCfdi.Resultado r = CancelacionCfdi.interpretar(ACUSE_201);
        assertTrue(r.isCancelado());
        assertTrue(r.isDescontarTimbre());
        assertEquals(r.getCodigo(), "201");
        assertTrue(r.getAcuseXml().startsWith("<?xml"), r.getAcuseXml());
        assertTrue(r.getAcuseXml().endsWith("</acuse>"), r.getAcuseXml());
    }

    // S4: el acuse puede llegar envuelto en CDATA, como en el manual.
    @Test
    public void s4ElAcuseEnCdataTambienEsCancelado() {
        CancelacionCfdi.Resultado r = CancelacionCfdi.interpretar("<![CDATA[" + ACUSE_201 + "]]>");
        assertTrue(r.isCancelado());
        assertTrue(r.getAcuseXml().endsWith("</acuse>"), r.getAcuseXml());
    }

    // S4 y S6: 202 ya estaba cancelado; se marca cancelado, sin timbre ni acuse.
    @Test
    public void s4El202YaEstabaCancelado() {
        CancelacionCfdi.Resultado r = CancelacionCfdi.interpretar("202 - Folio Fiscal Previamente Cancelado");
        assertTrue(r.isCancelado());
        assertFalse(r.isDescontarTimbre());
        assertNull(r.getAcuseXml());
        assertEquals(r.getCodigo(), "202");
    }

    // S4 y S5: cualquier otro código, texto o vacío no es cancelación y se informa.
    @Test
    public void s4OtrosCodigosNoSonCancelacion() {
        String[] respuestas = {"205 - Folio Fiscal No Existente.", "208 Folio Sustitución invalido",
            "801 - En Proceso", "802 UUID No cancelable", "Error de conexión", "", null,
            "ACUSE: <acuse><Folios><EstatusUUID>205</EstatusUUID></Folios></acuse>"};
        for (String respuesta : respuestas) {
            CancelacionCfdi.Resultado r = CancelacionCfdi.interpretar(respuesta);
            assertFalse(r.isCancelado(), String.valueOf(respuesta));
            assertFalse(r.isDescontarTimbre(), String.valueOf(respuesta));
            assertNull(r.getAcuseXml(), String.valueOf(respuesta));
            assertNotNull(r.getMensaje(), String.valueOf(respuesta));
        }
        assertEquals(CancelacionCfdi.interpretar("205 - Folio Fiscal No Existente.").getCodigo(), "205");
        assertTrue(CancelacionCfdi.interpretar("802 UUID No cancelable").getMensaje().contains("802"));
        assertEquals(CancelacionCfdi.interpretar(
                "ACUSE: <acuse><Folios><EstatusUUID>205</EstatusUUID></Folios></acuse>").getCodigo(), "205");
    }
    // Si el PAC no responde y la excepción no trae mensaje, no se muestra «null».
    @Test
    public void elMensajeDeFallaNuncaDiceNull() {
        String sinMensaje = CancelacionCfdi.mensajeFalla(new javax.xml.ws.WebServiceException((String) null));
        assertFalse(sinMensaje.contains("null"), sinMensaje);
        assertTrue(sinMensaje.startsWith("No se pudo cancelar el recibo"), sinMensaje);
        assertTrue(sinMensaje.contains("no se canceló"), sinMensaje);

        String conMensaje = CancelacionCfdi.mensajeFalla(new java.net.SocketTimeoutException("Read timed out"));
        assertTrue(conMensaje.contains("Read timed out"), conMensaje);

        assertFalse(CancelacionCfdi.mensajeFalla(null).contains("null"));
    }
    // El acuse se descarga y se manda por correo con el UUID cancelado en el nombre y en el texto.
    @Test
    public void elAcuseSeNombraYSeExplicaConElUuid() {
        assertEquals(CancelacionCfdi.nombreArchivoAcuse(UUID.toLowerCase()), "AcuseCancelacion_" + UUID + ".xml");
        assertEquals(CancelacionCfdi.asuntoCorreoAcuse("Nomina Diciembre"), "Cancelación del recibo de nómina: Nomina Diciembre");
        String texto = CancelacionCfdi.textoCorreoAcuse("Nomina Diciembre", UUID, "02");
        assertTrue(texto.contains(UUID), texto);
        assertTrue(texto.contains("Nomina Diciembre"), texto);
        assertTrue(texto.contains("02 - Comprobante emitido con errores sin relación"), texto);
        assertTrue(CancelacionCfdi.textoCorreoAcuse("N", UUID, "01").contains("01 - Comprobante emitido con errores con relación"));
        assertTrue(CancelacionCfdi.textoCorreoAcuse("N", UUID, "03").contains("03 - No se llevó a cabo la operación"));
    }
}
