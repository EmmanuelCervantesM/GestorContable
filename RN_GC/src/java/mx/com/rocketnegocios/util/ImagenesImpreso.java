package mx.com.rocketnegocios.util;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * Logo y código QR de un impreso (R9 y R10 de {@code TODO/riesgos-timbrado-cancelacion.md}). Los
 * reportes de Jasper piden la ruta de cada imagen, así que se escriben en archivos temporales propios
 * de cada impreso y se borran al cerrar. Antes eran dos archivos fijos de la carpeta web, iguales para
 * todos los usuarios: un PDF podía salir con el logo o el QR de otro.
 *
 * <p>Sin logo o sin QR la ruta es {@code null} y el reporte deja el espacio en blanco.
 */
public final class ImagenesImpreso implements Closeable {

    private final File logo;
    private final File qr;

    public ImagenesImpreso(byte[] logo, byte[] qr) throws IOException {
        this.logo = escribir(logo);
        this.qr = escribir(qr);
    }

    /** Ruta del logo, o {@code null} si no hay. */
    public String getLogo() {
        return logo == null ? null : logo.getPath();
    }

    /** Ruta del código QR, o {@code null} si no hay (vistas previas). */
    public String getQr() {
        return qr == null ? null : qr.getPath();
    }

    @Override
    public void close() {
        borrar(logo);
        borrar(qr);
    }

    private static File escribir(byte[] imagen) throws IOException {
        if (imagen == null || imagen.length == 0) {
            return null;
        }
        File archivo = temporal(".png");
        Files.write(archivo.toPath(), imagen);
        return archivo;
    }

    /** Archivo temporal que solo puede leer el servidor, con nombre distinto en cada llamada. */
    public static File temporal(String extension) throws IOException {
        return Files.createTempFile("rngc-", extension).toFile();
    }

    /** Borra el archivo si existe; no falla si es {@code null}. */
    public static void borrar(File archivo) {
        if (archivo != null) {
            archivo.delete();
        }
    }
}
