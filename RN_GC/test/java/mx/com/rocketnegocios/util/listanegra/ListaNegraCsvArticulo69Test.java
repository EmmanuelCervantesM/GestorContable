package mx.com.rocketnegocios.util.listanegra;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.nio.charset.Charset;
import mx.com.rocketnegocios.entities.RnGcListaNegraRevisionTbl;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import org.testng.annotations.Test;

/**
 * Artículo 69 del CFF, créditos firmes: el CSV del SAT trae el RFC en la primera columna y el
 * supuesto en la cuarta. Renglones tomados del archivo Firmes.csv del 03/12/2026 (ISO-8859-1).
 */
public class ListaNegraCsvArticulo69Test {

    private static final String ENCABEZADO = "RFC,RAZON SOCIAL,TIPO PERSONA,SUPUESTO,FECHA DE PRIMERA PUBLICACION,ENTIDAD FEDERATIVA";

    private static ListaNegraCsv.Resultado leer(String... renglones) {
        StringBuilder csv = new StringBuilder(ENCABEZADO).append("\r\n");
        for (String r : renglones) {
            csv.append(r).append("\r\n");
        }
        return ListaNegraCsv.leer(csv.toString().getBytes(Charset.forName("ISO-8859-1")), TipoListaNegra.LISTA_69_FIRMES);
    }

    @Test
    public void leeRfcNombreSupuestoYFecha() {
        ListaNegraCsv.Resultado r = leer("AAG090703QT6,APLICA AGUASCALIENTES SA DE CV,M,FIRMES,01/01/2014,CIUDAD DE MEXICO",
                "AAGL5405077Y7,JOSE LUIS ANDRADE GARCIA,F,FIRMES,01/01/2014,NUEVO LEON");
        assertNull(r.getError());
        assertEquals(r.getFilas().size(), 2);
        RnGcListaNegraTbl ln = r.getFilas().get(0);
        assertEquals(ln.getRfc(), "AAG090703QT6");
        assertEquals(ln.getNombreContribuyente(), "APLICA AGUASCALIENTES SA DE CV");
        assertEquals(ln.getSituacionContribuyente(), "FIRMES");
        assertEquals(ln.getPublicacionSATdefinitivos(), "01/01/2014");
        assertTrue(r.getErrores().isEmpty());
    }

    @Test
    public void nombreEntreComillasConComaYEnie() {
        ListaNegraCsv.Resultado r = leer("AAÑ090703QT6,\"ALVAREZ Y FLORES, MUÑOZ SC\",M,FIRMES,15/03/2020,JALISCO");
        assertNull(r.getError());
        assertEquals(r.getFilas().get(0).getRfc(), "AAÑ090703QT6");
        assertEquals(r.getFilas().get(0).getNombreContribuyente(), "ALVAREZ Y FLORES, MUÑOZ SC");
    }

    @Test
    public void rfcInvalidoSeReportaYNoSeCarga() {
        ListaNegraCsv.Resultado r = leer("NOESRFC,ALGUIEN,F,FIRMES,01/01/2014,JALISCO");
        assertEquals(r.getFilas().size(), 0);
        assertEquals(r.getErrores().size(), 1);
    }

    @Test
    public void elCsvDel69BNoSeAceptaComoArticulo69() {
        byte[] csv = "No,RFC,Nombre del Contribuyente,Situación del contribuyente\n1,AAA010101AAA,X,Definitivo\n".getBytes(Charset.forName("ISO-8859-1"));
        assertTrue(ListaNegraCsv.leer(csv, TipoListaNegra.LISTA_69_FIRMES).getError() != null);
    }

    @Test
    public void listaConUrlDelSatYSinBloqueoEnManual() {
        assertEquals(TipoListaNegra.LISTA_69_FIRMES.getUrlCsv(),
                "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGR/Firmes.csv");
        assertEquals(TipoListaNegra.porEtiqueta("69 Créditos firmes"), TipoListaNegra.LISTA_69_FIRMES);
        assertTrue(TipoListaNegra.LISTA_69B.isBloqueaCuentaEnManual());
        assertTrue(!TipoListaNegra.LISTA_69_FIRMES.isBloqueaCuentaEnManual());
    }

    @Test
    public void firmesEsRojoYVigente() {
        assertEquals(SemaforoListaNegra.color("FIRMES"), SemaforoListaNegra.ROJO);
        assertTrue(SemaforoListaNegra.vigente("FIRMES"));
    }

    /** La revisión diaria guarda «CSV <lista>»; tiene que caber en la columna fuente de la bitácora. */
    @Test
    public void laFuenteDeLaRevisionAutomaticaCabeEnLaBitacora() {
        for (TipoListaNegra tipo : TipoListaNegra.values()) {
            String fuente = RnGcListaNegraRevisionTbl.fuenteCsv(tipo.getEtiqueta());
            assertTrue(fuente.length() <= RnGcListaNegraRevisionTbl.LARGO_FUENTE, fuente);
        }
        assertEquals(RnGcListaNegraRevisionTbl.fuenteCsv(TipoListaNegra.LISTA_69_FIRMES.getEtiqueta()), "CSV 69 Créditos firmes");
    }
}
