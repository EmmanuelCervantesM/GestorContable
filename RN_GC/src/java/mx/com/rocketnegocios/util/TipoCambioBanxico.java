package mx.com.rocketnegocios.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tipos de cambio del dólar que se proponen para un CFDI, tomados del SIE de Banxico. El usuario puede elegir
 * otro o escribirlo.
 *
 * <ol>
 * <li>El que Banxico publicó en el DOF el día anterior o, si no publicó, el último (CFF, artículo 20, tercer
 * párrafo). Es la serie SF60653: trae el FIX por fecha de liquidación, dos días hábiles después de
 * determinarlo, y por eso el valor de una fecha es el que salió en el DOF antes de ella, también en inhábiles.</li>
 * <li>El último FIX determinado antes de esa fecha (serie SF43718), que sale en el DOF un día hábil después.</li>
 * </ol>
 *
 * <p>El token va en la JVM option {@value #PROPIEDAD_TOKEN}. Sin él no se consulta y el tipo de cambio se
 * escribe a mano.</p>
 */
public final class TipoCambioBanxico {

    public static final String PROPIEDAD_TOKEN = "rn.gc.banxico.token";
    private static final String URL_SERIES = "https://www.banxico.org.mx/SieAPIRest/service/v1/series/";
    private static final String SERIE_DOF = "SF60653";
    private static final String SERIE_FIX = "SF43718";
    private static final int TIEMPO_MS = 8000;
    private static final Pattern DATO = Pattern.compile(
            "\"fecha\"\\s*:\\s*\"([0-9/]{10})\"\\s*,\\s*\"dato\"\\s*:\\s*\"([0-9,]+\\.[0-9]+)\"");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Map<LocalDate, List<Opcion>> CONSULTADOS = new ConcurrentHashMap<>();

    private TipoCambioBanxico() {
    }

    /** Un tipo de cambio que se le ofrece al usuario. */
    public static final class Opcion implements java.io.Serializable {

        private final double valor;
        private final String texto;

        Opcion(double valor, String texto) {
            this.valor = valor;
            this.texto = texto;
        }

        public double getValor() {
            return valor;
        }

        public String getTexto() {
            return texto;
        }
    }

    /** Pesos por dólar para un CFDI o un pago de esa fecha, primero el del DOF; vacía si no se pudo consultar. */
    public static List<Opcion> dolar(Date fecha) {
        String token = System.getProperty(PROPIEDAD_TOKEN, "").trim();
        if (token.isEmpty()) {
            return Collections.emptyList();
        }
        LocalDate dia = fecha == null ? LocalDate.now()
                : new Date(fecha.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        List<Opcion> guardadas = CONSULTADOS.get(dia);
        if (guardadas != null) {
            return guardadas;
        }
        try {
            String dof = consultar(URL_SERIES + SERIE_DOF + "/datos/" + dia.minusDays(10) + "/" + dia, token);
            String fix = consultar(URL_SERIES + SERIE_FIX + "/datos/" + dia.minusDays(11) + "/" + dia.minusDays(1), token);
            List<Opcion> opciones = opciones(dia, dof, fix);
            // el valor de una fecha futura todavía puede cambiar
            if (opciones.size() == 2 && !dia.isAfter(LocalDate.now())) {
                CONSULTADOS.put(dia, opciones);
            }
            return opciones;
        } catch (IOException ex) {
            Logger.getLogger(TipoCambioBanxico.class.getName()).log(Level.WARNING,
                    "No se pudo consultar el tipo de cambio en Banxico", ex);
            return Collections.emptyList();
        }
    }

    static List<Opcion> opciones(LocalDate dia, String jsonDof, String jsonFix) {
        List<Opcion> opciones = new ArrayList<>();
        String[] dof = ultimoDato(jsonDof);
        if (dof != null) {
            opciones.add(new Opcion(numero(dof[1]), dof[1] + " - DOF, para el " + dia.format(FECHA) + " (CFF, art. 20)"));
        }
        String[] fix = ultimoDato(jsonFix);
        if (fix != null) {
            opciones.add(new Opcion(numero(fix[1]), fix[1] + " - FIX del " + fix[0]));
        }
        return opciones;
    }

    /** Fecha y valor del último dato de la respuesta, que viene en orden; {@code null} si no trae ninguno («N/E»). */
    static String[] ultimoDato(String json) {
        String[] ultimo = null;
        Matcher m = DATO.matcher(json == null ? "" : json);
        while (m.find()) {
            ultimo = new String[]{m.group(1), m.group(2)};
        }
        return ultimo;
    }

    private static double numero(String dato) {
        return Double.parseDouble(dato.replace(",", ""));
    }

    private static String consultar(String url, String token) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        try {
            con.setConnectTimeout(TIEMPO_MS);
            con.setReadTimeout(TIEMPO_MS);
            con.setRequestProperty("Bmx-Token", token);
            con.setRequestProperty("Accept", "application/json");
            if (con.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Banxico respondió " + con.getResponseCode());
            }
            try (InputStream in = con.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            con.disconnect();
        }
    }
}
