package mx.com.rocketnegocios.util.SatDocsAuto;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Lógica común de los page objects del SAT con e.firma (Constancia y Opinión).
 * Las subclases conservan solo su URL, sus locators propios y su rama de descarga.
 */
public abstract class SatDocsBase {

    /** Directorio de descarga por defecto. */
    public static final String DEFAULT_DOWNLOAD_DIR = "docs/downloads/";

    /** Binario de Google Chrome por defecto (el que usan pruebas y produccion); si no existe, Selenium usa el Chrome del sistema sin fallar. */
    public static final String DEFAULT_WEB_BINARY = "/opt/google/chrome/chrome";

    /** Espera explícita por defecto para interacciones DOM, en segundos. */
    public static final long DEFAULT_TIMEOUT_SECONDS = 30L;

    // Espera corta para pasos opcionales (pestaña e.firma): 10 s y no 5, porque con
    // arranque headless en frío la pestaña tarda más de 5 s y el timeout silencioso
    // quema luego los 30 s completos en el input del certificado (FAIL ~41 s).
    protected static final long SHORT_TIMEOUT_SECONDS = 10L;

    // Tope de carga de pagina (get() y clicks que navegan). Sin el, si el login del
    // SAT deja un script colgado el click espera los 180 s del cliente HTTP y falla
    // como UnreachableBrowserException en vez de un TimeoutException claro.
    public static final long PAGE_LOAD_TIMEOUT_SECONDS = 60L;

    /** Prefijo del payload PDF en línea dentro del iframe. */
    protected static final String PDF_BASE64_PREFIX = "data:application/pdf;base64,";

    // Pestaña e.firma del login unificado (arranca en CIEC): variante más tolerante.
    public static final By EFIRMA_TAB = By.cssSelector(
            "#buttonFiel, button#buttonFiel, [id*='buttonFiel' i], [id*='fiel' i][role='tab']");

    /** Input de archivo del certificado (*.cer), oculto tras el botón "Buscar". */
    public static final By CER_INPUT = By.cssSelector(
            "#fileCertificate,"
                    + " input[type='file'][accept*='cer' i],"
                    + " input[type='file'][name*='cer' i],"
                    + " input[type='file'][id*='cer' i]");

    /** Input de archivo de la llave privada (*.key), oculto igual que el *.cer. */
    public static final By KEY_INPUT = By.cssSelector(
            "#filePrivateKey,"
                    + " input[type='file'][accept*='key' i],"
                    + " input[type='file'][name*='key' i],"
                    + " input[type='file'][id*='key' i],"
                    + " input[type='file'][name*='llave' i]");

    /** Input de la contraseña de la llave privada. */
    public static final By PRIVATE_PASSWORD_INPUT = By.cssSelector(
            "#privateKeyPassword,"
                    + " input[type='password'][name*='contras' i],"
                    + " input[type='password'][name*='password' i],"
                    + " input[type='password'][name*='clave' i],"
                    + " input[type='password'][id*='password' i],"
                    + " input[type='password']");

    /** Botón de envío del formulario e.firma (input#submit, "Enviar"). */
    public static final By SUBMIT_BUTTON = By.cssSelector(
            "#submit,"
                    + " input[type='button'][value*='Enviar' i],"
                    + " input[onclick*='firmar' i],"
                    + " input[type='submit']");

    protected final WebDriver driver;
    protected final WebDriverWait wait;
    protected final WebDriverWait shortWait;
    protected final Path downloadDir;

    /**
     * @param driver         WebDriver activo (de {@code buildChromeDriverConDescargas})
     * @param downloadDir    directorio de descarga; se resuelve a absoluta y se crea
     * @param timeoutSeconds espera explícita para interacciones DOM, en segundos
     */
    protected SatDocsBase(WebDriver driver, String downloadDir, long timeoutSeconds) {
        if (driver == null) {
            throw new IllegalArgumentException("driver must not be null");
        }
        this.driver = driver;
        // Selenium 4: WebDriverWait recibe java.time.Duration.
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
        // Instancia compartida: cada until() reevalúa de cero, sin cambio de conducta.
        this.shortWait = new WebDriverWait(driver, Duration.ofSeconds(SHORT_TIMEOUT_SECONDS));
        this.downloadDir = resolveOrCreateDir(
                downloadDir == null || downloadDir.trim().isEmpty() ? DEFAULT_DOWNLOAD_DIR : downloadDir);
    }

    /**
     * Credenciales e.firma de vida corta en disco: Selenium solo acepta rutas reales,
     * así que los bytes de la BD se escriben a un temp dir y se borran al cerrar.
     */
    public static final class TempCredentials implements AutoCloseable {
        private final Path dir;
        private final Path cerFile;
        private final Path keyFile;

        private TempCredentials(Path dir, Path cerFile, Path keyFile) {
            this.dir = dir;
            this.cerFile = cerFile;
            this.keyFile = keyFile;
        }

        /** Valida los bytes, crea el temp dir y escribe firma.cer/firma.key. */
        public static TempCredentials write(byte[] cerBytes, byte[] keyBytes) throws IOException {
            if (cerBytes == null || cerBytes.length == 0) {
                throw new IllegalArgumentException("Certificate (.cer) bytes must not be empty");
            }
            if (keyBytes == null || keyBytes.length == 0) {
                throw new IllegalArgumentException("Private key (.key) bytes must not be empty");
            }
            Path dir = Files.createTempDirectory("fiel-");
            Path cerFile = dir.resolve("firma.cer");
            Path keyFile = dir.resolve("firma.key");
            try {
                Files.write(cerFile, cerBytes);
                Files.write(keyFile, keyBytes);
            } catch (IOException | RuntimeException e) {
                deleteQuietly(cerFile);
                deleteQuietly(keyFile);
                deleteQuietly(dir);
                throw e;
            }
            return new TempCredentials(dir, cerFile, keyFile);
        }

        /** Ruta absoluta del *.cer temporal. */
        public String cerPath() {
            return cerFile.toAbsolutePath().toString();
        }

        /** Ruta absoluta del *.key temporal. */
        public String keyPath() {
            return keyFile.toAbsolutePath().toString();
        }

        /** Borra ambos archivos y el dir; best-effort, nunca lanza. */
        @Override
        public void close() {
            deleteQuietly(cerFile);
            deleteQuietly(keyFile);
            deleteQuietly(dir);
        }
    }

    /** Borrado best-effort; el temp dir del SO se reclama aunque falle. */
    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Limpieza best-effort.
        }
    }

    /**
     * Selecciona la pestaña e.firma (el login arranca en CIEC). Tolera que el
     * formulario ya esté visible. El retorno se ignora en todos los callers.
     */
    protected void seleccionarEFirma(By tabLocator) {
        WebElement tab;
        try {
            tab = shortWait.until(ExpectedConditions.elementToBeClickable(tabLocator));
        } catch (TimeoutException alreadyOnEFirma) {
            // Formulario ya visible o pestaña ausente; loginConEFirma muestra fallas reales.
            return;
        }
        // Fuera del try: si la pagina e.firma no termina de cargar, el TimeoutException
        // de carga debe propagarse y no confundirse con "pestaña ausente".
        // El "tab" envía un formulario y recarga la página completa en el servidor de
        // login del SAT; el clic espera esa carga. Si se agota pero el formulario ya
        // está, se sigue; si no, se falla con la URL para saber dónde se quedó.
        try {
            tab.click();
        } catch (TimeoutException cargaAgotada) {
            if (formularioEFirmaPresente()) {
                return;
            }
            throw new TimeoutException("La página de e.firma del SAT no cargó en "
                    + PAGE_LOAD_TIMEOUT_SECONDS + " s (url: " + urlSinParametros() + ")", cargaAgotada);
        }
    }

    /** true si el input del *.cer ya está en la página; un navegador que no responde cuenta como ausente. */
    private boolean formularioEFirmaPresente() {
        try {
            return !driver.findElements(CER_INPUT).isEmpty();
        } catch (WebDriverException sinRespuesta) {
            return false;
        }
    }

    /** URL actual sin la consulta (la del login trae tokens de un solo uso que no van al log). */
    protected String urlSinParametros() {
        try {
            String url = driver.getCurrentUrl();
            int consulta = url == null ? -1 : url.indexOf('?');
            return consulta < 0 ? url : url.substring(0, consulta);
        } catch (RuntimeException ex) {
            return "desconocida";
        }
    }

    /**
     * Scripts que la página e.firma de {@code loginda.siat.sat.gob.mx} carga de forma
     * síncrona, relativos a {@code /nidp/x509SAT/js/}. Si el SAT agrega uno, la
     * precarga sigue sirviendo para los demás.
     */
    // Primero los tres que el balanceador deja sin respuesta: si la precarga se corta, ya están en caché.
    static final List<String> SCRIPTS_EFIRMA = java.util.Collections.unmodifiableList(java.util.Arrays.asList(
            "asn1/base64.js", "asn1/hex.js", "jquery/jquery-1.6.4.min.js",
            "sat/libs.min.js", "sjcl/sjcl.js", "sjcl/sha1.js",
            "jsrsasign/ext/jsbn.js", "jsrsasign/ext/jsbn2.js", "jsrsasign/ext/rsa.js",
            "jsrsasign/ext/rsa2.js", "jsrsasign/ext/base64.js", "jsrsasign/crypto-1.1.min.js",
            "jsrsasign/asn1hex-1.1.min.js", "jsrsasign/rsasign-1.2.min.js", "jsrsasign/x509-1.1.min.js",
            "cryptoJS/rollups/pbkdf2.js", "cryptoJS/rollups/tripledes.js", "cryptoJS/rollups/aes.js",
            "cryptoJS/rollups/rc2.js", "asn1/asn1.js"));

    /** Tope por script de la precarga, en milisegundos. */
    private static final int ESPERA_PRECARGA_MS = 10000;

    /**
     * Descarga uno por uno los scripts de la página e.firma para dejarlos en la caché
     * del navegador antes del clic. El balanceador del SAT deja sin respuesta las
     * últimas peticiones cuando el navegador pide los ~20 scripts a la vez (perfil
     * nuevo, sin caché), y la página nunca termina de cargar. Con la caché llena, la
     * página e.firma carga en menos de un segundo. Debe llamarse con la página de
     * login de ese servidor abierta (las rutas son relativas a su origen). Una falla
     * aquí solo se registra: el clic posterior sigue y muestra el error real.
     */
    protected void precargarScriptsEFirma() {
        if (!(driver instanceof JavascriptExecutor)) {
            return;
        }
        StringBuilder lista = new StringBuilder();
        for (String ruta : SCRIPTS_EFIRMA) {
            lista.append(lista.length() == 0 ? "" : ",").append('\'').append(ruta).append('\'');
        }
        String script = "var listo = arguments[arguments.length - 1];"
                + "var rutas = [" + lista + "]; var ok = 0;"
                + "function siguiente(i) {"
                + "  if (i >= rutas.length) { listo(ok + ' de ' + rutas.length); return; }"
                + "  var corte = new AbortController();"
                + "  var reloj = setTimeout(function () { corte.abort(); }, " + ESPERA_PRECARGA_MS + ");"
                + "  fetch('/nidp/x509SAT/js/' + rutas[i], {credentials: 'include', signal: corte.signal})"
                + "    .then(function (r) { return r.text().then(function () { if (r.ok) { ok++; } }); })"
                + "    .catch(function () {})"
                + "    .then(function () { clearTimeout(reloj); siguiente(i + 1); });"
                + "}"
                + "siguiente(0);";
        // Selenium corta un script a los 30 s; con el SAT lento no alcanza para todos.
        WebDriver.Timeouts tiempos = driver.manage().timeouts();
        Duration topeAnterior = tiempos.getScriptTimeout();
        tiempos.scriptTimeout(Duration.ofMillis((long) SCRIPTS_EFIRMA.size() * ESPERA_PRECARGA_MS + 5_000L));
        try {
            Object resultado = ((JavascriptExecutor) driver).executeAsyncScript(script);
            LOG_NAVEGADOR.log(Level.INFO, "Precarga de scripts e.firma: {0}", resultado);
        } catch (WebDriverException ex) {
            LOG_NAVEGADOR.log(Level.WARNING, "No se pudieron precargar los scripts de e.firma ({0}): {1}",
                    new Object[]{urlSinParametros(), ex.getClass().getSimpleName()});
        } finally {
            tiempos.scriptTimeout(topeAnterior);
        }
    }

    /**
     * El SAT oculta los inputs de archivo tras botones "Buscar" cuyo diálogo nativo
     * Selenium no puede manejar; mostrarlos por script y escribir la ruta es el
     * enfoque headless soportado.
     */
    protected void unhideFileInput(WebElement input) {
        if (driver instanceof JavascriptExecutor) {
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].style.display='block';"
                            + "arguments[0].style.visibility='visible';"
                            + "arguments[0].style.opacity='1';"
                            + "arguments[0].removeAttribute('hidden');",
                    input);
        }
    }

    /** Decodifica un payload base64 a downloadDir/filePrefix-yyyyMMdd-HHmmss.pdf. */
    protected File saveBase64Pdf(String base64Payload, String filePrefix) {
        byte[] bytes = Base64.getDecoder().decode(base64Payload.trim());
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
        Path target = downloadDir.resolve(filePrefix + stamp + ".pdf");
        try (FileOutputStream out = new FileOutputStream(target.toFile())) {
            out.write(bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save inline PDF to " + target, e);
        }
        return target.toFile();
    }

    /**
     * ChromeDriver cuyas descargas van directo al dir dado, sin diálogo, y cuyos PDF
     * se descargan como archivos en vez de abrirse en el visor embebido.
     *
     * @param downloadDirAbsoluteOrRelative se resuelve a absoluta y se crea
     */
    public static ChromeDriver buildChromeDriverConDescargas(String downloadDirAbsoluteOrRelative) {
        return buildChromeDriverConDescargas(downloadDirAbsoluteOrRelative, DEFAULT_WEB_BINARY);
    }

    /**
     * Igual que la anterior con override del binario: ruta nula/vacía o inexistente
     * usa el Chrome por defecto sin fallar. Headless activado por defecto.
     */
    public static ChromeDriver buildChromeDriverConDescargas(String downloadDirAbsoluteOrRelative,
            String browserBinaryPath) {
        return buildChromeDriverConDescargas(downloadDirAbsoluteOrRelative, browserBinaryPath, true);
    }

    /**
     * Igual que las anteriores con control explícito de headless ({@code false} para
     * depurar con ventana visible; {@code true} agrega {@code --headless=new}).
     */
    public static ChromeDriver buildChromeDriverConDescargas(String downloadDirAbsoluteOrRelative,
            String browserBinaryPath,
            boolean headless) {
        return buildChromeDriverConDescargas(downloadDirAbsoluteOrRelative, browserBinaryPath, headless, null);
    }

    /**
     * Igual que la anterior (binario por defecto, headless) con un perfil propio
     * para esta corrida. Ver {@link #cerrarNavegador(WebDriver, Path)}.
     */
    public static ChromeDriver buildChromeDriverConDescargas(String downloadDirAbsoluteOrRelative, Path perfilDir) {
        return buildChromeDriverConDescargas(downloadDirAbsoluteOrRelative, DEFAULT_WEB_BINARY, true, perfilDir);
    }

    /**
     * @param perfilDir si no es null, el navegador usa ese directorio como
     * {@code --user-data-dir}: identifica sin ambiguedad sus procesos para poder
     * cerrarlos con {@link #cerrarNavegador(WebDriver, Path)}.
     */
    public static ChromeDriver buildChromeDriverConDescargas(String downloadDirAbsoluteOrRelative,
            String browserBinaryPath,
            boolean headless,
            Path perfilDir) {
        Path dir = resolveOrCreateDir(downloadDirAbsoluteOrRelative == null
                || downloadDirAbsoluteOrRelative.trim().isEmpty()
                        ? DEFAULT_DOWNLOAD_DIR
                        : downloadDirAbsoluteOrRelative);
        Map<String, Object> prefs = new HashMap<String, Object>();
        prefs.put("download.default_directory", dir.toString());
        prefs.put("download.prompt_for_download", Boolean.FALSE);
        prefs.put("download.directory_upgrade", Boolean.TRUE);
        prefs.put("plugins.always_open_pdf_externally", Boolean.TRUE);
        prefs.put("safebrowsing.enabled", Boolean.TRUE);
        ChromeOptions options = new ChromeOptions();
        options.setExperimentalOption("prefs", prefs);
        // Sin PageLoadStrategy.EAGER a propósito: con EAGER el get() vuelve en
        // DOMContentLoaded a mitad de redirects, antes de que arranque el SPA Angular,
        // y la espera de la pestaña e.firma expira en silencio (mismo FAIL ~41 s).
        if (headless) {
            options.addArguments("--headless=new", "--disable-gpu", "--window-size=1920,1080");
        }
        // Solo flags seguros de arranque/render: --disable-dev-shm-usage evita presión
        // en /dev/shm de contenedores/VMs; el resto salta tareas de primer arranque.
        // Sin --no-sandbox (debilita el sandbox) ni imágenes desactivadas (el SPA del
        // login necesita sus sub-recursos de imagen para mostrar el formulario e.firma).
        options.addArguments("--disable-dev-shm-usage",
                "--disable-extensions",
                "--no-first-run",
                "--no-default-browser-check");
        if (perfilDir != null) {
            options.addArguments(ARG_PERFIL + perfilDir.toAbsolutePath());
        }
        if (browserBinaryPath != null && !browserBinaryPath.trim().isEmpty()
                && new File(browserBinaryPath.trim()).isFile()) {
            options.setBinary(browserBinaryPath.trim());
        }
        ChromeDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(PAGE_LOAD_TIMEOUT_SECONDS));
        return driver;
    }

    private static final Logger LOG_NAVEGADOR = Logger.getLogger(SatDocsBase.class.getName());

    private static final String ARG_PERFIL = "--user-data-dir=";

    /** Tiempo que se espera a que el navegador cierre solo antes de forzarlo. */
    private static final long ESPERA_CIERRE_MS = 3000;

    /**
     * Cierra el navegador y garantiza que no quede ningun proceso vivo.
     *
     * <p>{@code driver.quit()} no basta en este servidor: Selenium no logra
     * detener chromedriver a tiempo ("stop timeout of 2000 ms was exceeded" /
     * "Unable to kill process"), lo mata a la fuerza y el navegador queda
     * huerfano (adoptado por init) con ~700 MB, uno por cada documento
     * generado. Ademas ignora SIGTERM en ese estado. Por eso, despues de
     * {@code quit()}, se terminan los procesos cuyo comando incluye el
     * {@code --user-data-dir} unico de esta corrida (nunca los de otra) y todos
     * sus descendientes: primero SIGTERM y, si siguen vivos tras
     * {@link #ESPERA_CIERRE_MS}, SIGKILL.
     * Solo en sistemas con {@code pgrep}/{@code pkill} (Linux/macOS).
     */
    public static void cerrarNavegador(WebDriver driver, Path perfilDir) {
        if (driver != null) {
            try {
                driver.quit();
            } catch (Exception ex) {
                LOG_NAVEGADOR.log(Level.FINE, "driver.quit() fallo; se cierran los procesos del perfil", ex);
            }
        }
        if (perfilDir == null || File.separatorChar != '/') {
            return;
        }
        String patron = escaparRegex(ARG_PERFIL + perfilDir.toAbsolutePath());
        try {
            // El proceso principal lleva el perfil en su linea de comandos; sus hijos
            // (zygote, renderers) no siempre, por eso se cierra el arbol completo.
            Set<String> pids = arbolDeProcesos(salida("pgrep", "-f", "--", patron));
            if (pids.isEmpty()) {
                return;
            }
            senal("-TERM", pids);
            long limite = System.currentTimeMillis() + ESPERA_CIERRE_MS;
            while (!vivos(pids).isEmpty() && System.currentTimeMillis() < limite) {
                Thread.sleep(200);
            }
            Set<String> restantes = vivos(pids);
            if (!restantes.isEmpty()) {
                senal("-KILL", restantes);
                LOG_NAVEGADOR.log(Level.WARNING, "Navegador del perfil {0} cerrado con SIGKILL ({1} procesos)",
                        new Object[]{perfilDir, restantes.size()});
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException ex) {
            LOG_NAVEGADOR.log(Level.WARNING, "No se pudieron cerrar los procesos del navegador del perfil " + perfilDir, ex);
        }
    }

    /** Los PIDs dados mas todos sus descendientes. */
    private static Set<String> arbolDeProcesos(List<String> raices) throws IOException, InterruptedException {
        Set<String> todos = new LinkedHashSet<>(raices);
        Deque<String> pendientes = new ArrayDeque<>(raices);
        while (!pendientes.isEmpty()) {
            for (String hijo : salida("pgrep", "-P", pendientes.poll())) {
                if (todos.add(hijo)) {
                    pendientes.add(hijo);
                }
            }
        }
        return todos;
    }

    private static Set<String> vivos(Set<String> pids) {
        Set<String> vivos = new LinkedHashSet<>();
        for (String pid : pids) {
            if (new File("/proc/" + pid).exists()) {
                vivos.add(pid);
            }
        }
        return vivos;
    }

    private static void senal(String senal, Set<String> pids) throws IOException, InterruptedException {
        List<String> comando = new ArrayList<>();
        comando.add("kill");
        comando.add(senal);
        comando.addAll(pids);
        salida(comando.toArray(new String[0]));
    }

    /** Ejecuta el comando y devuelve sus lineas de salida (leidas completas, sin cortar el pipe). */
    private static List<String> salida(String... comando) throws IOException, InterruptedException {
        Process proceso = new ProcessBuilder(comando).redirectErrorStream(true).start();
        List<String> lineas = new ArrayList<>();
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(proceso.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                if (linea.trim().matches("\\d+")) {
                    lineas.add(linea.trim());
                }
            }
        }
        if (!proceso.waitFor(5, TimeUnit.SECONDS)) {
            proceso.destroyForcibly();
        }
        return lineas;
    }

    /** Escapa la ruta para usarla literal en el regex extendido de pgrep/pkill. */
    private static String escaparRegex(String texto) {
        return texto.replaceAll("([\\\\.^$|?*+()\\[\\]{}])", "\\\\$1");
    }

    protected static Path toAbsolutePath(String dir) {
        return Paths.get(dir).toAbsolutePath().normalize();
    }

    protected static Path resolveOrCreateDir(String dir) {
        Path path = toAbsolutePath(dir);
        try {
            Files.createDirectories(path);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create directory: " + path, e);
        }
        return path;
    }

    /**
     * Valida un archivo de credencial: debe existir (en producción, temp de
     * {@code loginConEFirma(byte[], byte[], String)} desde los BLOBs) y coincidir
     * la extensión.
     */
    protected static File requireCredentialFile(String path, String expectedExtension) {
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Credential file path must not be empty");
        }
        File candidate = new File(path.trim());
        if (!candidate.isFile()) {
            throw new IllegalStateException("Credential file not found: '" + path + "'");
        }
        if (!candidate.getName().toLowerCase().endsWith(expectedExtension)) {
            throw new IllegalStateException("Credential file '" + candidate.getAbsolutePath()
                    + "' does not end with expected extension " + expectedExtension);
        }
        return candidate;
    }

    /** Directorio de descarga absoluto (creado al construir). */
    public Path getDownloadDir() {
        return downloadDir;
    }
}
