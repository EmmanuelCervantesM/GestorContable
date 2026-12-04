package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

import org.testng.annotations.Test;

/**
 * Carta porte 3.1, atributo MaterialPeligroso de cada mercancía: solo va («Sí», con acento, como
 * lo pide el XSD) cuando el producto está marcado como peligroso; sin marca no se escribe, como en
 * el ejemplo real del cliente (tractocamión, sin MaterialPeligroso).
 */
public class MercanciaCartaPorteTest {

    @Test
    public void sinMarcaNoSeEscribe() {
        assertNull(MercanciaCartaPorte.materialPeligroso(null));
        assertNull(MercanciaCartaPorte.materialPeligroso(""));
    }

    @Test
    public void marcadoComoNoPeligrosoNoSeEscribe() {
        assertNull(MercanciaCartaPorte.materialPeligroso("0"));
    }

    @Test
    public void marcadoComoPeligrosoEsSiConAcento() {
        assertEquals(MercanciaCartaPorte.materialPeligroso("1"), "Sí");
    }
}
