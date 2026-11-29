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

    private static final String SUELDO = "<nomina12:Percepcion TipoPercepcion=\"001\" Clave=\"001\" Concepto=\"Sueldo\" ImporteGravado=\"1000.00\" ImporteExento=\"0.00\"/>";

    /** Recibo de indemnización: régimen 13, contrato 09, nómina E con periodicidad 99 y solo la percepción dada. */
    private static String finiquito(String tipo) throws IOException {
        String xml = asimilado().replace("TipoRegimen=\"09\"", "TipoRegimen=\"13\"")
                .replace("TipoNomina=\"O\"", "TipoNomina=\"E\"").replace("PeriodicidadPago=\"04\"", "PeriodicidadPago=\"99\"")
                .replace(SUELDO, "").replace("</nomina12:Percepciones>", percepcion(tipo, "100.00", "0.00"));
        if (!xml.contains("TipoPercepcion=\"" + tipo + "\"")) {
            throw new IllegalStateException("no se armó el finiquito");
        }
        return xml;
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

    /** Percepción con un nodo hijo (HorasExtra o AccionesOTitulos). */
    private static String percepcionCon(String tipo, String hijo) {
        return "<nomina12:Percepcion TipoPercepcion=\"" + tipo + "\" Clave=\"" + tipo + "\" Concepto=\"X\" ImporteGravado=\"100.00\" ImporteExento=\"0.00\">"
                + hijo + "</nomina12:Percepcion></nomina12:Percepciones>";
    }

    private static final String HORAS_EXTRA = "<nomina12:HorasExtra Dias=\"1\" TipoHoras=\"01\" HorasExtra=\"2\" ImportePagado=\"100.00\"/>";
    private static final String ACCIONES = "<nomina12:AccionesOTitulos ValorMercado=\"10.00\" PrecioAlOtorgarse=\"5.00\"/>";
    private static final String INCAPACIDADES = "<nomina12:Incapacidades><nomina12:Incapacidad DiasIncapacidad=\"1\" TipoIncapacidad=\"02\" ImporteMonetario=\"10.00\"/></nomina12:Incapacidades>";

    /** Agrega una deducción después de las percepciones. */
    private static String conDeduccion(String xml, String tipo) {
        return xml.replace("</nomina12:Percepciones>", "</nomina12:Percepciones><nomina12:Deducciones TotalOtrasDeducciones=\"10.00\"><nomina12:Deduccion TipoDeduccion=\""
                + tipo + "\" Clave=\"" + tipo + "\" Concepto=\"X\" Importe=\"10.00\"/></nomina12:Deducciones>");
    }

    /** Agrega el nodo Incapacidades al final del complemento. */
    private static String conIncapacidades(String xml) {
        return xml.replace("</nomina12:Nomina>", INCAPACIDADES + "</nomina12:Nomina>");
    }

    /** Agrega un otro pago, con su nodo hijo si se da. */
    private static String conOtroPago(String xml, String tipo, String hijo) {
        return xml.replace("</nomina12:Percepciones>", "</nomina12:Percepciones><nomina12:OtrosPagos><nomina12:OtroPago TipoOtroPago=\"" + tipo
                + "\" Clave=\"" + tipo + "\" Concepto=\"X\" Importe=\"10.00\">" + hijo + "</nomina12:OtroPago></nomina12:OtrosPagos>");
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
        String xml = conIndemnizacion(finiquito("022"));
        assertTrue(ReglasNomina.revisar(xml).isEmpty(), ReglasNomina.revisar(xml).toString());
    }

    @Test
    public void nom78IndemnizacionSinNodo() throws IOException {
        assertRegla(ReglasNomina.revisar(finiquito("025")), "NOM78");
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
        String xml = valida().replace("</nomina12:Percepciones>", percepcion("001", "0.00", "0.00"));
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

    @Test
    public void nom84HorasExtraSinNodo() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("</nomina12:Percepciones>", percepcion("019", "100.00", "0.00"))), "NOM84");
    }

    @Test
    public void nom85NodoHorasExtraEnOtraPercepcion() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("</nomina12:Percepciones>", percepcionCon("001", HORAS_EXTRA))), "NOM85");
    }

    @Test
    public void nom82AccionesSinNodo() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("</nomina12:Percepciones>", percepcion("045", "100.00", "0.00"))), "NOM82");
    }

    @Test
    public void nom83NodoAccionesEnOtraPercepcion() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("</nomina12:Percepciones>", percepcionCon("001", ACCIONES))), "NOM83");
    }

    @Test
    public void horasExtraYAccionesConSuNodoNoSonError() throws IOException {
        String horas = valida().replace("</nomina12:Percepciones>", percepcionCon("019", HORAS_EXTRA));
        String acciones = valida().replace("</nomina12:Percepciones>", percepcionCon("045", ACCIONES));
        assertTrue(ReglasNomina.revisar(horas).isEmpty(), ReglasNomina.revisar(horas).toString());
        assertTrue(ReglasNomina.revisar(acciones).isEmpty(), ReglasNomina.revisar(acciones).toString());
    }

    @Test
    public void nom86IncapacidadSinNodo() throws IOException {
        assertRegla(ReglasNomina.revisar(valida().replace("</nomina12:Percepciones>", percepcion("014", "0.00", "100.00"))), "NOM86");
    }

    @Test
    public void nom94DeduccionPorIncapacidadSinNodo() throws IOException {
        assertRegla(ReglasNomina.revisar(conDeduccion(valida(), "006")), "NOM94");
    }

    @Test
    public void incapacidadConSuNodoNoEsError() throws IOException {
        String percepcion = conIncapacidades(valida().replace("</nomina12:Percepciones>", percepcion("014", "0.00", "10.00")));
        String deduccion = conIncapacidades(conDeduccion(valida(), "006"));
        assertTrue(ReglasNomina.revisar(percepcion).isEmpty(), ReglasNomina.revisar(percepcion).toString());
        assertTrue(ReglasNomina.revisar(deduccion).isEmpty(), ReglasNomina.revisar(deduccion).toString());
    }

    @Test
    public void nom98CompensacionSinNodo() throws IOException {
        assertRegla(ReglasNomina.revisar(conOtroPago(valida(), "004", "")), "NOM98");
    }

    @Test
    public void compensacionConSuNodoYOtroPagoComunNoSonError() throws IOException {
        String compensacion = conOtroPago(valida(), "004", "<nomina12:CompensacionSaldosAFavor SaldoAFavor=\"50.00\" Año=\"2025\" RemanenteSalFav=\"40.00\"/>");
        String viaticos = conOtroPago(valida(), "003", "");
        assertTrue(ReglasNomina.revisar(compensacion).isEmpty(), ReglasNomina.revisar(compensacion).toString());
        assertTrue(ReglasNomina.revisar(viaticos).isEmpty(), ReglasNomina.revisar(viaticos).toString());
    }

    @Test
    public void regimen13SoloConPercepcionesDeIndemnizacion() throws IOException {
        String xml = conIndemnizacion(finiquito("023")).replace("</nomina12:Percepciones>", SUELDO + "</nomina12:Percepciones>");
        List<String> errores = ReglasNomina.revisar(xml);
        assertRegla(errores, "Régimen 13");
        assertTrue(errores.get(0).contains("solo van las percepciones 022, 023 o 025 (hay 001)"), errores.toString());
    }

    @Test
    public void regimen13SinPercepcionDeIndemnizacion() throws IOException {
        String xml = finiquito("022").replace("TipoPercepcion=\"022\" Clave=\"022\"", "TipoPercepcion=\"001\" Clave=\"001\"");
        List<String> errores = ReglasNomina.revisar(xml);
        assertRegla(errores, "Régimen 13");
        assertTrue(errores.get(0).contains("(hay 001)"), errores.toString());
    }

    @Test
    public void regimen13ConNominaOrdinaria() throws IOException {
        String xml = conIndemnizacion(finiquito("022")).replace("TipoNomina=\"E\"", "TipoNomina=\"O\"")
                .replace("PeriodicidadPago=\"99\"", "PeriodicidadPago=\"04\"");
        List<String> errores = ReglasNomina.revisar(xml);
        assertRegla(errores, "Régimen 13");
        assertTrue(errores.get(0).contains("TipoNomina E"), errores.toString());
    }

    @Test
    public void reciboOrdinarioSinRegimen13SigueSinErrores() throws IOException {
        String xml = valida().replace("</nomina12:Percepciones>", percepcion("002", "50.00", "0.00"));
        assertTrue(ReglasNomina.revisar(xml).isEmpty(), ReglasNomina.revisar(xml).toString());
    }

    @Test
    public void nom87IncapacidadesNoSumanLaPercepcion014() throws IOException {
        String xml = conIncapacidades(valida().replace("</nomina12:Percepciones>", percepcion("014", "0.00", "50.00")));
        List<String> errores = ReglasNomina.revisar(xml);
        assertRegla(errores, "NOM87");
        assertTrue(errores.get(0).contains("10.00") && errores.get(0).contains("50.00"), errores.toString());
    }

    @Test
    public void nom87CuentaGravadoMasExento() throws IOException {
        String xml = conIncapacidades(valida().replace("</nomina12:Percepciones>", percepcion("014", "4.00", "6")));
        assertTrue(ReglasNomina.revisar(xml).isEmpty(), ReglasNomina.revisar(xml).toString());
    }

    @Test
    public void nom95DeduccionNoIgualALasIncapacidades() throws IOException {
        String xml = conIncapacidades(conDeduccion(valida(), "006").replace("Importe=\"10.00\"/></nomina12:Deducciones>", "Importe=\"25.00\"/></nomina12:Deducciones>"));
        List<String> errores = ReglasNomina.revisar(xml);
        assertRegla(errores, "NOM95");
        assertTrue(errores.get(0).contains("25.00") && errores.get(0).contains("10.00"), errores.toString());
    }

    @Test
    public void incapacidadSinImporteNoSumaParaNom87YNom95() throws IOException {
        String sinImporte = " ImporteMonetario=\"10.00\"";
        String xml = conIncapacidades(conDeduccion(valida(), "006")).replace(sinImporte, "");
        assertRegla(ReglasNomina.revisar(xml), "NOM95");
    }
}
