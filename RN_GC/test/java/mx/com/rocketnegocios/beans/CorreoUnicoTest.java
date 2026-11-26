package mx.com.rocketnegocios.beans;

import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.testng.annotations.Test;

/**
 * Todos los correos salen por {@link ServicioCorreo}: usa la cuenta de {@code mail/RNGC} y respeta
 * {@code rn.gc.correo.redirigir}. Un envío propio, con la cuenta en el código, les escribiría a
 * destinatarios reales desde una copia de la BD de producción.
 */
public class CorreoUnicoTest {

    private static final Path FUENTES = Paths.get("RN_GC/src/java");
    private static final String[] PROHIBIDO = {"new PasswordAuthentication(", "Transport.send(", "transport.sendMessage("};

    @Test
    public void soloServicioCorreoMandaCorreos() throws IOException {
        List<String> hallazgos = new ArrayList<>();
        try (Stream<Path> archivos = Files.walk(FUENTES)) {
            archivos.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.getFileName().toString().equals("ServicioCorreo.java"))
                    .forEach(p -> revisar(p, hallazgos));
        }
        assertTrue(hallazgos.isEmpty(), "Envíos fuera de ServicioCorreo: " + hallazgos);
    }

    private static void revisar(Path archivo, List<String> hallazgos) {
        List<String> lineas;
        try {
            lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        for (int i = 0; i < lineas.size(); i++) {
            String linea = lineas.get(i).trim();
            if (linea.startsWith("//") || linea.startsWith("*")) {
                continue;
            }
            for (String p : PROHIBIDO) {
                if (linea.contains(p)) {
                    hallazgos.add(FUENTES.relativize(archivo) + ":" + (i + 1));
                }
            }
        }
    }
}
