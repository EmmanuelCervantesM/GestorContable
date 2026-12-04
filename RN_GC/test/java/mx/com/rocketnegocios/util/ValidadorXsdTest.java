package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.testng.annotations.Test;

/** A1: validación del XML contra los XSD del SAT antes de mandarlo al PAC. */
public class ValidadorXsdTest {

    private static String nominaValida() throws IOException {
        try (InputStream in = ValidadorXsdTest.class.getResourceAsStream("/xml/nomina-valida.xml")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) >= 0) {
                out.write(buffer, 0, leidos);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    @Test
    public void nominaValidaNoTieneErrores() throws IOException {
        List<String> errores = ValidadorXsd.revisar(nominaValida());

        assertTrue(errores.isEmpty(), "errores: " + errores);
    }

    @Test
    public void sindicalizadoSinAcentoSeRechaza() throws IOException {
        String xml = nominaValida().replace("Sindicalizado=\"Sí\"", "Sindicalizado=\"Si\"");

        List<String> errores = ValidadorXsd.revisar(xml);

        assertFalse(errores.isEmpty());
        assertTrue(errores.toString().contains("Sindicalizado"), "errores: " + errores);
    }

    @Test
    public void claveDeCatalogoInexistenteSeRechaza() throws IOException {
        String xml = nominaValida().replace("TipoRegimen=\"02\"", "TipoRegimen=\"77\"");

        List<String> errores = ValidadorXsd.revisar(xml);

        assertTrue(errores.toString().contains("TipoRegimen"), "errores: " + errores);
    }

    @Test
    public void complementoSinXsdLocalNoEsError() throws IOException {
        String impLocal = "<implocal:ImpuestosLocales xmlns:implocal=\"http://www.sat.gob.mx/implocal\" version=\"1.0\""
                + " TotaldeRetenciones=\"0.00\" TotaldeTraslados=\"0.00\"/>";
        String xml = nominaValida().replace("</cfdi:Complemento>", impLocal + "</cfdi:Complemento>");

        List<String> errores = ValidadorXsd.revisar(xml);

        assertTrue(errores.isEmpty(), "errores: " + errores);
    }

    @Test
    public void bomAlInicioNoEsError() throws IOException {
        List<String> errores = ValidadorXsd.revisar("﻿" + nominaValida());

        assertTrue(errores.isEmpty(), "errores: " + errores);
    }

    @Test
    public void xmlMalFormadoSeRechaza() {
        List<String> errores = ValidadorXsd.revisar("<cfdi:Comprobante");

        assertFalse(errores.isEmpty());
    }

    @Test
    public void conLaPropiedadEnFalseNoSeValida() {
        String anterior = System.getProperty(ValidadorXsd.PROPIEDAD_VALIDAR);
        System.setProperty(ValidadorXsd.PROPIEDAD_VALIDAR, "false");
        try {
            assertTrue(ValidadorXsd.revisar("<cfdi:Comprobante").isEmpty());
        } finally {
            if (anterior == null) {
                System.clearProperty(ValidadorXsd.PROPIEDAD_VALIDAR);
            } else {
                System.setProperty(ValidadorXsd.PROPIEDAD_VALIDAR, anterior);
            }
        }
    }

    @Test
    public void resumenNoPasaDelMaximo() {
        String texto = ValidadorXsd.resumen(Arrays.asList("uno muy largo", "dos muy largo"), 40);

        assertEquals(texto.length(), 40);
        assertTrue(texto.endsWith("..."));
    }
}
