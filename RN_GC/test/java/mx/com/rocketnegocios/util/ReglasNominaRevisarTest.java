package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.testng.annotations.Test;

/** CTR-15.7: reglas de la matriz de nómina rev. E revisadas sobre el XML antes de timbrar. */
public class ReglasNominaRevisarTest {

    private static final String EMISOR = "<nomina12:Emisor RegistroPatronal=\"Y5634567105\"/>";

    private static String valida() throws IOException {
        try (InputStream in = ReglasNominaRevisarTest.class.getResourceAsStream("/xml/nomina-valida.xml")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) >= 0) {
                out.write(buffer, 0, leidos);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /** Recibo de asimilado: contrato 09, régimen 09, sin Emisor ni datos de seguridad social. */
    private static String asimilado() throws IOException {
        return valida().replace(EMISOR, "")
                .replace("NumSeguridadSocial=\"12345678901\" FechaInicioRelLaboral=\"2020-01-01\" Antigüedad=\"P363W\" ", "")
                .replace("RiesgoPuesto=\"1\" ", "").replace("SalarioDiarioIntegrado=\"70.00\" ", "")
                .replace("TipoContrato=\"01\"", "TipoContrato=\"09\"").replace("TipoRegimen=\"02\"", "TipoRegimen=\"09\"");
    }

    private static String percepcion(String tipo, String gravado, String exento) {
        return "<nomina12:Percepcion TipoPercepcion=\"" + tipo + "\" Clave=\"" + tipo + "\" Concepto=\"X\" ImporteGravado=\""
                + gravado + "\" ImporteExento=\"" + exento + "\"/></nomina12:Percepciones>";
    }

    private static String conSubsidio(String xml, String causado) {
        return xml.replace("</nomina12:Percepciones>", "</nomina12:Percepciones><nomina12:OtrosPagos><nomina12:OtroPago TipoOtroPago=\"002\" Clave=\"002\" Concepto=\"Subsidio\" Importe=\"10.00\"><nomina12:SubsidioAlEmpleo SubsidioCausado=\""
                + causado + "\"/></nomina12:OtroPago></nomina12:OtrosPagos>");
    }

    /** Agrega TotalSeparacionIndemnizacion y el nodo SeparacionIndemnizacion (NOM78). */
    private static String conIndemnizacion(String xml) {
        return xml.replace("<nomina12:Percepciones ", "<nomina12:Percepciones TotalSeparacionIndemnizacion=\"100.00\" ")
                .replace("</nomina12:Percepciones>", "<nomina12:SeparacionIndemnizacion TotalPagado=\"100.00\" NumAñosServicio=\"1\" UltimoSueldoMensOrd=\"1000.00\" IngresoAcumulable=\"0.00\" IngresoNoAcumulable=\"100.00\"/></nomina12:Percepciones>");
    }

    private static void assertRegla(List<String> errores, String regla) {
        assertEquals(errores.size(), 1, "errores: " + errores);
        assertTrue(errores.get(0).startsWith(regla + ":"), "errores: " + errores);
    }

    @Test
    public void sueldoYAsimiladoValidosNoTienenErrores() throws IOException {
        assertTrue(ReglasNomina.revisar(valida()).isEmpty(), ReglasNomina.revisar(valida()).toString());
        assertTrue(ReglasNomina.revisar(asimilado()).isEmpty(), ReglasNomina.revisar(asimilado()).toString());
    }

    @Test
    public void nom33OrdinariaConPeriodicidad99() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("PeriodicidadPago=\"04\"", "PeriodicidadPago=\"99\"")), "NOM33");
    }

    @Test
    public void nom34ExtraordinariaSinPeriodicidad99() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("TipoNomina=\"O\"", "TipoNomina=\"E\"")), "NOM34");
    }

    @Test
    public void nom42SueldoSinRegistroPatronal() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace(EMISOR, "")), "NOM42");
    }

    @Test
    public void nom43AsimiladoConRegistroPatronal() throws IOException {
        String xml = asimilado().replace("<nomina12:Receptor", EMISOR + "<nomina12:Receptor");
        assertRegla(ReglasNomina.revisar(xml), "NOM43");
    }

    @Test
    public void nom44RegistroPatronalSinNumSeguridadSocial() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("NumSeguridadSocial=\"12345678901\" ", "")), "NOM44");
    }

    @Test
    public void nom57ContratoDeSueldosConRegimenDeAsimilados() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("TipoRegimen=\"02\"", "TipoRegimen=\"09\"")), "NOM57");
    }

    @Test
    public void nom58ContratoDeAsimiladosConRegimenDeSueldos() throws IOException {
        assertRegla(ReglasNomina.revisar(asimilado().replace("TipoRegimen=\"09\"", "TipoRegimen=\"02\"")), "NOM58");
    }

    @Test
    public void indemnizacionSoloConRegimen13() throws IOException {
        String xml = conIndemnizacion(valida().replace("</nomina12:Percepciones>", percepcion("022", "100.00", "0.00")));
        assertRegla(ReglasNomina.revisar(xml), "Régimen 13");
    }

    @Test
    public void regimen13ConContrato09NoEsError() throws IOException {
        String xml = asimilado().replace("TipoRegimen=\"09\"", "TipoRegimen=\"13\"")
                .replace("</nomina12:Percepciones>", percepcion("022", "100.00", "0.00"));
        xml = conIndemnizacion(xml);
        assertTrue(ReglasNomina.revisar(xml).isEmpty(), ReglasNomina.revisar(xml).toString());
    }

    @Test
    public void nom78IndemnizacionSinNodo() throws IOException {
        String xml = asimilado().replace("TipoRegimen=\"09\"", "TipoRegimen=\"13\"")
                .replace("</nomina12:Percepciones>", percepcion("025", "100.00", "0.00"));
        assertRegla(ReglasNomina.revisar(xml), "NOM78");
    }

    @Test
    public void nom79JubilacionSinNodo() throws IOException {
        String xml = valida().replace("</nomina12:Percepciones>", percepcion("039", "100.00", "0.00"));
        assertRegla(ReglasNomina.revisar(xml), "NOM79");
    }

    @Test
    public void nom79NodoSinJubilacion() throws IOException {
        String xml = valida().replace("<nomina12:Percepciones ", "<nomina12:Percepciones TotalJubilacionPensionRetiro=\"0.00\" ")
                .replace("</nomina12:Percepciones>", "<nomina12:JubilacionPensionRetiro TotalUnaExhibicion=\"100.00\" IngresoAcumulable=\"0.00\" IngresoNoAcumulable=\"0.00\"/></nomina12:Percepciones>");
        assertRegla(ReglasNomina.revisar(xml), "NOM79");
    }

    @Test
    public void nom79JubilacionConNodoNoEsError() throws IOException {
        String xml = valida().replace("<nomina12:Percepciones ", "<nomina12:Percepciones TotalJubilacionPensionRetiro=\"100.00\" ")
                .replace("</nomina12:Percepciones>", percepcion("044", "100.00", "0.00"))
                .replace("</nomina12:Percepciones>", "<nomina12:JubilacionPensionRetiro TotalParcialidad=\"100.00\" MontoDiario=\"10.00\" IngresoAcumulable=\"0.00\" IngresoNoAcumulable=\"0.00\"/></nomina12:Percepciones>");
        assertTrue(ReglasNomina.revisar(xml).isEmpty(), ReglasNomina.revisar(xml).toString());
    }

    @Test
    public void nom63ClabeConBanco() throws IOException {
        String xml = valida().replace("ClaveEntFed=\"CMX\"", "ClaveEntFed=\"CMX\" Banco=\"002\" CuentaBancaria=\"002180700000000001\"");
        assertRegla(ReglasNomina.revisar(xml), "NOM63");
    }

    @Test
    public void nom65CuentaDe10SinBanco() throws IOException {
        String xml = valida().replace("ClaveEntFed=\"CMX\"", "ClaveEntFed=\"CMX\" CuentaBancaria=\"5512345678\"");
        assertRegla(ReglasNomina.revisar(xml), "NOM65");
    }

    @Test
    public void clabeSinBancoYTarjetaConBancoNoSonError() throws IOException {
        String clabe = valida().replace("ClaveEntFed=\"CMX\"", "ClaveEntFed=\"CMX\" CuentaBancaria=\"002180700000000001\"");
        String tarjeta = valida().replace("ClaveEntFed=\"CMX\"", "ClaveEntFed=\"CMX\" Banco=\"002\" CuentaBancaria=\"4152313800000000\"");
        assertTrue(ReglasNomina.revisar(clabe).isEmpty(), ReglasNomina.revisar(clabe).toString());
        assertTrue(ReglasNomina.revisar(tarjeta).isEmpty(), ReglasNomina.revisar(tarjeta).toString());
    }

    @Test
    public void nom75y110PercepcionConGravadoYExentoEnCero() throws IOException {
        String xml = valida().replace("</nomina12:Percepciones>", percepcion("019", "0.00", "0.00"));
        assertRegla(ReglasNomina.revisar(xml), "NOM75/NOM110");
    }

    @Test
    public void nom109PercepcionTipo038ConExento() throws IOException {
        String xml = valida().replace("</nomina12:Percepciones>", percepcion("038", "10.00", "5.00"));
        assertRegla(ReglasNomina.revisar(xml), "NOM109");
    }

    @Test
    public void nom101SubsidioMayorA628() throws IOException {
        assertRegla(ReglasNomina.revisar(conSubsidio(valida(), "628.01")), "NOM101");
        assertTrue(ReglasNomina.revisar(conSubsidio(valida(), "628.00")).isEmpty());
    }

    @Test
    public void nom108SubsidioMayorA20_66PorDia() throws IOException {
        String xml = valida().replace("NumDiasPagados=\"15\"", "NumDiasPagados=\"32\"");
        assertRegla(ReglasNomina.revisar(conSubsidio(xml, "661.13")), "NOM108");
        assertTrue(ReglasNomina.revisar(conSubsidio(xml, "661.12")).isEmpty());
    }

    @Test
    public void condicionesDePagoNoDebeExistir() throws IOException {
        String xml = valida().replace("MetodoPago=\"PUE\"", "MetodoPago=\"PUE\" CondicionesDePago=\"Contado\"");
        assertRegla(ReglasNomina.revisar(xml), "CondicionesDePago");
    }

    @Test
    public void xmlMalFormadoLoReportaElXsd() {
        assertTrue(ReglasNomina.revisar("<cfdi:Comprobante").isEmpty());
        assertTrue(ReglasNomina.revisar(null).isEmpty());
    }

    @Test
    public void resumenNoPasaDelMaximo() {
        String texto = ReglasNomina.resumen(java.util.Arrays.asList("NOM33: uno", "NOM42: dos"), 50);

        assertTrue(texto.startsWith("El recibo no cumple las reglas del SAT: NOM33"), texto);
        assertEquals(texto.length(), 50);
        assertTrue(texto.endsWith("..."));
    }
}
