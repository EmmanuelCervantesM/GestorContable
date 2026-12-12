package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.testng.annotations.Test;

/**
 * «Contraseña e-mail» de «Datos del usuario» (Certificados) es opcional: vacía no debe impedir guardar
 * los demás datos (por ejemplo la CURP del patrón); si se captura, lleva al menos 8 caracteres.
 */
public class ContraseniaCorreoOpcionalTest {

    private static String campo() throws IOException {
        String vista = new String(Files.readAllBytes(
                Paths.get("RN_GC/web/serv/rnGcCertificadosTbl/List.xhtml")), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("<p:inputText id=\"contraseniaCorreo\".*?</p:inputText>", Pattern.DOTALL).matcher(vista);
        assertTrue(m.find(), "no se encontró el campo contraseniaCorreo");
        return m.group();
    }

    private static Pattern patron(String campo) {
        Matcher m = Pattern.compile("<f:validateRegex pattern=\"([^\"]*)\"").matcher(campo);
        assertTrue(m.find(), "el campo debe validar con f:validateRegex: " + campo);
        return Pattern.compile(m.group(1));
    }

    @Test
    public void vaciaSeAceptaYCapturadaPideOchoCaracteres() throws IOException {
        String campo = campo();
        assertFalse(campo.contains("validateLength"), "validateLength rechaza la cadena vacía: " + campo);
        Pattern p = patron(campo);
        assertTrue(p.matcher("").matches(), "vacía debe aceptarse");
        assertFalse(p.matcher("1234567").matches(), "con 7 caracteres debe rechazarse");
        assertTrue(p.matcher("12345678").matches(), "con 8 caracteres debe aceptarse");
        assertTrue(campo.contains("validatorMessage=\"La contraseña del e-mail debe tener al menos 8 caracteres.\""), campo);
    }
}
