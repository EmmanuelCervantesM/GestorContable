package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

/** D16: el PAC siempre se llama por HTTPS, en pruebas y en producción. */
public class ConfigPacTest {

    @Test
    public void pruebasYProduccionVanPorHttps() {
        assertEquals(ConfigPac.URL_PRUEBAS, "https://pruebas.sefactura.com.mx:8443");
        assertTrue(ConfigPac.URL_PRODUCCION.startsWith("https://"), ConfigPac.URL_PRODUCCION);
    }

    @Test
    public void sinPropiedadSeUsaLaDePruebas() {
        String anterior = System.getProperty(ConfigPac.PROPIEDAD_URL);
        System.clearProperty(ConfigPac.PROPIEDAD_URL);
        try {
            assertEquals(ConfigPac.url(), ConfigPac.URL_PRUEBAS);
            System.setProperty(ConfigPac.PROPIEDAD_URL, ConfigPac.URL_PRODUCCION);
            assertEquals(ConfigPac.url(), ConfigPac.URL_PRODUCCION);
        } finally {
            if (anterior == null) {
                System.clearProperty(ConfigPac.PROPIEDAD_URL);
            } else {
                System.setProperty(ConfigPac.PROPIEDAD_URL, anterior);
            }
        }
    }
}
