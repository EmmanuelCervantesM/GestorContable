package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.testng.annotations.Test;

/**
 * El complemento Carta Porte 3.1 se valida contra su XSD antes del PAC. La base es una carta porte
 * timbrada en el portal del SAT, con los datos personales cambiados por datos de prueba.
 */
public class ValidadorXsdCartaPorteTest {

    private static final String MERCANCIA = "Descripcion=\"TRACTOCAMION\"";

    private static String cartaPorte() throws IOException {
        try (InputStream in = ValidadorXsdCartaPorteTest.class.getResourceAsStream("/xml/carta-porte-31.xml")) {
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
    public void cartaPorteTimbradaNoTieneErrores() throws IOException {
        List<String> errores = ValidadorXsd.revisar(cartaPorte());
        assertTrue(errores.isEmpty(), "errores: " + errores);
    }

    @Test
    public void materialPeligrosoSinAcentoSeRechaza() throws IOException {
        String xml = cartaPorte();
        assertTrue(xml.contains(MERCANCIA));
        List<String> errores = ValidadorXsd.revisar(xml.replace(MERCANCIA, MERCANCIA + " MaterialPeligroso=\"Si\""));
        assertFalse(errores.isEmpty());
        assertTrue(errores.toString().contains("MaterialPeligroso"), "errores: " + errores);
    }

    @Test
    public void materialPeligrosoConAcentoEsValidoParaElEsquema() throws IOException {
        List<String> errores = ValidadorXsd.revisar(cartaPorte().replace(MERCANCIA, MERCANCIA + " MaterialPeligroso=\"No\""));
        assertTrue(errores.isEmpty(), "errores: " + errores);
    }
}
