package mx.com.rocketnegocios.util.listanegra;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.nio.charset.Charset;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Artículo 69 del CFF, supuestos de créditos exigibles, no localizados y sentencias: mismo formato
 * que créditos firmes. Renglones tomados de los CSV del SAT del 03/12/2026 (ISO-8859-1).
 */
public class ListaNegraCsvArticulo69OtrosTest {

    @DataProvider
    public Object[][] listas() {
        return new Object[][]{
            {TipoListaNegra.LISTA_69_EXIGIBLES, "69 Créditos exigibles", "Exigibles.csv",
                "RFC,RAZON SOCIAL,TIPO PERSONA,SUPUESTO,FECHA DE PRIMERA PUBLICACION,ENTIDAD FEDERATIVA",
                "ECO870828GL3,EMPRESA CONTRATISTA EN OBRAS MINERAS JOMARGO SA DE CV,M,EXIGIBLES,01/01/2014,GUANAJUATO",
                "ECO870828GL3", "EXIGIBLES"},
            {TipoListaNegra.LISTA_69_NO_LOCALIZADOS, "69 No localizados", "No_localizados.csv",
                "RFC,RAZON SOCIAL,TIPO PERSONA,SUPUESTO,FECHA DE PRIMERA PUBLICACION,ENTIDAD FEDERATIVA",
                "DMC990622AG8,2 M CONSTRUCTORA SA DE CV,M,NO LOCALIZADOS,01/01/2014,CIUDAD DE MEXICO",
                "DMC990622AG8", "NO LOCALIZADOS"},
            {TipoListaNegra.LISTA_69_SENTENCIAS, "69 Sentencias", "Sentencias.csv",
                "RFC,RAZÓN SOCIAL,TIPO PERSONA,SUPUESTO,FECHAS DE PRIMERA PUBLICACION,ENTIDAD FEDERATIVA",
                "AAKA5806108N2,ALFREDO ADAME VON KNOOP,F,SENTENCIAS,01/01/2014,CIUDAD DE MEXICO",
                "AAKA5806108N2", "SENTENCIAS"},};
    }

    @Test(dataProvider = "listas")
    public void leeElCsvDelSatYAvisaSinBloquearEnManual(TipoListaNegra tipo, String etiqueta, String archivo,
            String encabezado, String renglon, String rfc, String supuesto) {
        byte[] csv = (encabezado + "\r\n" + renglon + "\r\n").getBytes(Charset.forName("ISO-8859-1"));
        ListaNegraCsv.Resultado r = ListaNegraCsv.leer(csv, tipo);
        assertNull(r.getError());
        assertEquals(r.getFilas().size(), 1);
        RnGcListaNegraTbl ln = r.getFilas().get(0);
        assertEquals(ln.getRfc(), rfc);
        assertEquals(ln.getSituacionContribuyente(), supuesto);
        assertEquals(ln.getPublicacionSATdefinitivos(), "01/01/2014");
        assertEquals(tipo.getEtiqueta(), etiqueta);
        assertEquals(TipoListaNegra.porEtiqueta(etiqueta), tipo);
        assertEquals(tipo.getUrlCsv(),
                "https://wu1agsprosta001.blob.core.windows.net/agsc-publicaciones/Datos_abiertos/Documents_AGR/" + archivo);
        assertFalse(tipo.isBloqueaCuentaEnManual());
        assertEquals(SemaforoListaNegra.color(supuesto), SemaforoListaNegra.ROJO);
        assertTrue(SemaforoListaNegra.vigente(supuesto));
    }

    /** En el 69-B, «Sentencia Favorable» sigue en gris (salió de la lista). */
    @Test
    public void laSentenciaFavorableDel69BSigueEnGris() {
        assertEquals(SemaforoListaNegra.color("Sentencia Favorable"), SemaforoListaNegra.GRIS);
        assertFalse(SemaforoListaNegra.vigente("Sentencia Favorable"));
    }

    /** El CSV de sentencias trae RFC con espacio duro (0xA0) al final; se limpia como cualquier espacio. */
    @Test
    public void rfcConEspacioDuroAlFinalSeLee() {
        String csv = "RFC,RAZÓN SOCIAL,TIPO PERSONA,SUPUESTO,FECHAS DE PRIMERA PUBLICACION,ENTIDAD FEDERATIVA\r\n"
                + "TCC100304121\u00A0,TEXTIL,M,SENTENCIAS,01/07/2022,JALISCO\r\n";
        ListaNegraCsv.Resultado r = ListaNegraCsv.leer(csv.getBytes(Charset.forName("ISO-8859-1")), TipoListaNegra.LISTA_69_SENTENCIAS);
        assertTrue(r.getErrores().isEmpty(), r.getErrores().toString());
        assertEquals(r.getFilas().get(0).getRfc(), "TCC100304121");
    }
}
