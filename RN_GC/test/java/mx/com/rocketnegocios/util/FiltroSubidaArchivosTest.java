package mx.com.rocketnegocios.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * El explorador de archivos solo debe ofrecer los tipos que pide cada campo:
 * el atributo {@code accept} filtra esa ventana; {@code allowTypes} solo
 * rechaza el archivo después de elegirlo.
 */
public class FiltroSubidaArchivosTest {

    private static final Pattern SUBIDA = Pattern.compile("<p:fileUpload\\b[^>]*>");
    private static final Pattern TIPOS = Pattern.compile("\\(([a-z|]+)\\)\\$/");

    @Test
    public void todaSubidaFiltraElExploradorConLosTiposQueAdmite() throws IOException {
        List<Path> vistas;
        try (Stream<Path> rutas = Files.walk(Paths.get("RN_GC/web"))) {
            vistas = rutas.filter(r -> r.toString().endsWith(".xhtml")).collect(Collectors.toList());
        }
        List<String> sinFiltro = new ArrayList<>();
        int subidas = 0;
        for (Path vista : vistas) {
            Matcher m = SUBIDA.matcher(leer(vista));
            while (m.find()) {
                subidas++;
                String accept = atributo(m.group(), "accept");
                if (accept.isEmpty()) {
                    sinFiltro.add(vista.toString());
                    continue;
                }
                Matcher tipos = TIPOS.matcher(atributo(m.group(), "allowTypes"));
                if (tipos.find()) {
                    assertEquals(extensiones(accept.replace(".", ""), ","),
                            extensiones(tipos.group(1), "\\|"), vista.toString());
                }
            }
        }
        assertTrue(subidas > 0, "no se encontró ningún p:fileUpload");
        assertTrue(sinFiltro.isEmpty(), "subidas sin accept: " + sinFiltro);
    }

    @Test
    public void elRegistroPideCerOKeySegunElCampo() throws IOException {
        String vista = leer(Paths.get("RN_GC/web/public/crearCuenta.xhtml"));
        assertEquals(acceptDe(vista, "certificadoCer"), ".cer");
        assertEquals(acceptDe(vista, "certificadoKey"), ".key");
        assertEquals(acceptDe(vista, "certificadoCsdCer"), ".cer");
        assertEquals(acceptDe(vista, "certificadoCsdKey"), ".key");
        assertEquals(acceptDe(vista, "logoDespacho"), ".png");
    }

    private static String acceptDe(String vista, String campo) {
        Matcher m = SUBIDA.matcher(vista);
        while (m.find()) {
            if (m.group().contains("registroPublicoController." + campo + "}")) {
                return atributo(m.group(), "accept");
            }
        }
        fail("no se encontró la subida de " + campo);
        return "";
    }

    private static String atributo(String etiqueta, String nombre) {
        Matcher m = Pattern.compile("\\b" + nombre + "=\"([^\"]*)\"").matcher(etiqueta);
        return m.find() ? m.group(1) : "";
    }

    private static TreeSet<String> extensiones(String lista, String separador) {
        return new TreeSet<>(Arrays.asList(lista.split(separador)));
    }

    private static String leer(Path ruta) throws IOException {
        return new String(Files.readAllBytes(ruta), StandardCharsets.UTF_8);
    }
}
