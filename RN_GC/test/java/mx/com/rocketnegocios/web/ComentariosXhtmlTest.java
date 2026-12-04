package mx.com.rocketnegocios.web;

import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.testng.annotations.Test;

/**
 * Facelets no ignora los comentarios HTML: al dibujar la página evalúa el EL que tengan dentro. Un
 * botón comentado con {@code actionListener="#{bean.metodo()}"} ejecuta el método en cada
 * actualización. Así, el botón «Usar dirección fiscal» comentado de Facturas_2_0.xhtml vaciaba la
 * dirección del destino de la carta porte. El código viejo se borra o va en {@code <ui:remove>}.
 */
public class ComentariosXhtmlTest {

    private static final Pattern COMENTARIO = Pattern.compile("<!--(.*?)-->", Pattern.DOTALL);
    private static final Pattern ACCION = Pattern.compile("(?:actionListener|action|listener)\\s*=\\s*\"(#\\{[^\"]*\\})\"");

    private static Path web() {
        Path p = Paths.get("RN_GC", "web");
        return Files.isDirectory(p) ? p : Paths.get("web");
    }

    /** Acciones con EL dentro de comentarios HTML, como «archivo:línea: expresión». */
    static List<String> accionesComentadas(Path archivo, String contenido) {
        List<String> halladas = new ArrayList<>();
        Matcher c = COMENTARIO.matcher(contenido);
        while (c.find()) {
            Matcher a = ACCION.matcher(c.group(1));
            while (a.find()) {
                int linea = contenido.substring(0, c.start(1) + a.start()).split("\n", -1).length;
                halladas.add(archivo + ":" + linea + ": " + a.group(1));
            }
        }
        return halladas;
    }

    @Test
    public void detectaUnBotonComentado() {
        String xhtml = "<h:form>\n<!--<p:commandButton actionListener=\"#{facturarContoller.direccionFiscal()}\"/>-->\n</h:form>";
        assertTrue(accionesComentadas(Paths.get("x.xhtml"), xhtml).contains("x.xhtml:2: #{facturarContoller.direccionFiscal()}"));
    }

    @Test
    public void ningunaPaginaTieneAccionesComentadas() throws IOException {
        List<String> halladas = new ArrayList<>();
        try (Stream<Path> archivos = Files.walk(web())) {
            for (Path f : archivos.filter(p -> p.toString().endsWith(".xhtml")).collect(Collectors.toList())) {
                halladas.addAll(accionesComentadas(f, new String(Files.readAllBytes(f), StandardCharsets.UTF_8)));
            }
        }
        assertTrue(halladas.isEmpty(), "acciones dentro de comentarios HTML: " + halladas);
    }
}
