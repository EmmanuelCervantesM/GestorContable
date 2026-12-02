package mx.com.rocketnegocios.util.listanegra;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import org.testng.SkipException;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * CTR-12.2: con varios renglones del mismo RFC en el 69-B se muestra el episodio con el último
 * movimiento (la fecha más nueva de sus publicaciones en el SAT o en el DOF) y los demás que
 * siguen en Presunto o Definitivo se guardan como episodios abiertos, con lo necesario para armar
 * su liga al DOF.
 */
public class ListaNegraCsvTest {

    private static final String ENCABEZADO = "No,RFC,Nombre del Contribuyente,Situación del contribuyente,"
            + "Número y fecha de oficio global de presunción SAT,Publicación página SAT presuntos,"
            + "Número y fecha de oficio global de presunción DOF,Publicación DOF presuntos,"
            + "Número y fecha de oficio global de contribuyentes que desvirtuaron SAT,Publicación página SAT desvirtuados,"
            + "Número y fecha de oficio global de contribuyentes que desvirtuaron DOF,Publicación DOF desvirtuados,"
            + "Número y fecha de oficio global de definitivos SAT,Publicación página SAT definitivos,"
            + "Número y fecha de oficio global de definitivos DOF,Publicación DOF definitivos,"
            + "Número y fecha de oficio global de sentencia favorable SAT,Publicación página SAT sentencia favorable,"
            + "Número y fecha de oficio global de sentencia favorable DOF,Publicación DOF sentencia favorable";

    // Renglones del CSV del SAT al 31/10/2026.
    private static final String RTA_12346 = "12346,RTA110526V30,\"RECURSOS TECNOLOGICOS APLICADOS REVIEW, S.A. DE C.V.\",Presunto,"
            + "500-05-2021-26189 de fecha 03 de noviembre de 2021,03/11/2021,500-05-2021-26189 de fecha 03 de noviembre de 2021,15/12/2021,,,,,,,,,,,,";
    private static final String RTA_12347 = "12347,RTA110526V30,\"RECURSOS TECNOLOGICOS APLICADOS REVIEW, S.A. DE C.V.\",Definitivo,"
            + "500-05-2021-15394 de fecha 1 de julio de 2021,01/07/2021,500-05-2021-15394 de fecha 1 de julio de 2021,13/09/2021,,,,,"
            + "500-05-2022-5921 de fecha 15 de febrero de 2022,15/02/2022,500-05-2022-5921 de fecha 15 de febrero de 2022,10/03/2022,,,,";
    private static final String RTA_12348 = "12348,RTA110526V30,\"RECURSOS TECNOLOGICOS APLICADOS REVIEW, S.A. DE C.V.\",Sentencia Favorable,"
            + "500-05-2017-16054 de fecha 28 de abril de 2017,01/05/2017,500-05-2017-16054 de fecha 28 de abril de 2017,29/05/2017,,,,,"
            + "500-05-2017-32168 de fecha 26 de septiembre de 2017,26/09/2017,500-05-2017-32168 de fecha 26 de septiembre de 2017,26/10/2017,"
            + "500-05-2023-4075 de fecha 09 de febrero de 2023,10/02/2023,500-05-2023-4075 de fecha 09 de febrero de 2023,13/03/2023";
    private static final String CACL_1802 = "1802,CACL7806172Y1,CARMONA CARDENAS LINO,Presunto,"
            + "500-05-2018-20880 de fecha 02 de agosto de 2018,02/08/2018,500-05-2018-20880 de fecha 02 de agosto de 2018,27/08/2018,,,,,,,,,,,,";
    private static final String CACL_1803 = "1803,CACL7806172Y1,CARMONA CARDENAS LINO,Definitivo,"
            + "500-05-2018-14381 de fecha 02 de julio de 2018,02/07/2018,500-05-2018-14381 de fecha 02 de julio de 2018,18/07/2018,,,,,"
            + "500-05-2019-7322 de fecha 15 de marzo de 2019,15/03/2019,500-05-2019-7322 de fecha 15 de marzo de 2019,16/04/2019,,,,";
    private static final String UNICO = "1,AAA010101AAA,UNO SOLO,Definitivo,"
            + "500-05-2018-1 de fecha 01 de enero de 2018,01/01/2018,500-05-2018-1 de fecha 01 de enero de 2018,15/01/2018,,,,,"
            + "500-05-2018-2 de fecha 01 de junio de 2018,01/06/2018,500-05-2018-2 de fecha 01 de junio de 2018,15/06/2018,,,,";

    private static ListaNegraCsv.Resultado leer(String... renglones) {
        StringBuilder csv = new StringBuilder("\"Información actualizada al 31 de octubre de 2026\"\n")
                .append("Listado completo de contribuyentes (Artículo 69-B del CFF),,,,,,,,,,,,,,,,,,,\n")
                .append(ENCABEZADO).append('\n');
        for (String r : renglones) {
            csv.append(r).append('\n');
        }
        return ListaNegraCsv.leer(csv.toString().getBytes(StandardCharsets.UTF_8), TipoListaNegra.LISTA_69B);
    }

    private static RnGcListaNegraTbl unico(ListaNegraCsv.Resultado r) {
        assertNull(r.getError());
        assertEquals(r.getFilas().size(), 1);
        return r.getFilas().get(0);
    }

    @Test
    public void rtaMuestraSentenciaYGuardaDosAbiertos() {
        RnGcListaNegraTbl ln = unico(leer(RTA_12346, RTA_12347, RTA_12348));

        assertEquals(ln.getSituacionContribuyente(), "Sentencia Favorable");
        List<EpisodioAbierto> abiertos = EpisodioAbierto.deTexto(ln.getEpisodiosAbiertos());
        assertEquals(abiertos.size(), 2);
        assertEquals(abiertos.get(0).getNo(), "12347");
        assertEquals(abiertos.get(0).getSituacion(), "Definitivo");
        assertEquals(abiertos.get(0).getEtapa(), "Definitivo");
        assertEquals(abiertos.get(0).getOficio(), "500-05-2022-5921");
        assertEquals(abiertos.get(0).getFechaDof(), "10/03/2022");
        assertEquals(abiertos.get(1).getNo(), "12346");
        assertEquals(abiertos.get(1).getSituacion(), "Presunto");
        assertEquals(abiertos.get(1).getEtapa(), "Presunción");
        assertEquals(abiertos.get(1).getOficio(), "500-05-2021-26189");
        assertEquals(abiertos.get(1).getFechaDof(), "15/12/2021");
        assertEquals(EpisodioAbierto.aviso(abiertos),
                "Tiene 2 episodios abiertos: Definitivo (oficio 500-05-2022-5921) y Presunto (oficio 500-05-2021-26189)");
    }

    @Test
    public void elOrdenDeLosRenglonesNoCambiaElResultado() {
        RnGcListaNegraTbl ln = unico(leer(RTA_12348, RTA_12346, RTA_12347));

        assertEquals(ln.getSituacionContribuyente(), "Sentencia Favorable");
        assertEquals(EpisodioAbierto.deTexto(ln.getEpisodiosAbiertos()).size(), 2);
    }

    @Test
    public void ganaElUltimoMovimientoNoElQueEmpezoAlUltimo() {
        // El Presunto 1802 empezó después (02/08/2018) pero el Definitivo 1803 se movió al último (16/04/2019).
        RnGcListaNegraTbl ln = unico(leer(CACL_1802, CACL_1803));

        assertEquals(ln.getSituacionContribuyente(), "Definitivo");
        List<EpisodioAbierto> abiertos = EpisodioAbierto.deTexto(ln.getEpisodiosAbiertos());
        assertEquals(abiertos.size(), 1);
        assertEquals(abiertos.get(0).getNo(), "1802");
        assertEquals(EpisodioAbierto.aviso(abiertos), "Tiene 1 episodio abierto: Presunto (oficio 500-05-2018-20880)");
    }

    @Test
    public void unRfcSinRepetirNoTraeAbiertos() {
        RnGcListaNegraTbl ln = unico(leer(UNICO));

        assertNull(ln.getEpisodiosAbiertos());
        assertTrue(EpisodioAbierto.deTexto(ln.getEpisodiosAbiertos()).isEmpty());
        assertEquals(EpisodioAbierto.aviso(EpisodioAbierto.deTexto(null)), "");
    }

    @Test
    public void losRepetidosSeSiguenReportando() {
        ListaNegraCsv.Resultado r = leer(RTA_12346, RTA_12347, RTA_12348);

        assertEquals(r.getRepetidos(), Arrays.asList(
                "RFC RTA110526V30: se tomó el registro 6 (Sentencia Favorable) en lugar del 4 (Presunto).",
                "RFC RTA110526V30: se tomó el registro 6 (Sentencia Favorable) en lugar del 5 (Definitivo)."));
    }

    @Test
    public void elTextoGuardadoSeLeeIgual() {
        List<EpisodioAbierto> antes = EpisodioAbierto.deTexto(unico(leer(RTA_12346, RTA_12347, RTA_12348)).getEpisodiosAbiertos());
        String texto = EpisodioAbierto.aTexto(antes);

        List<EpisodioAbierto> despues = EpisodioAbierto.deTexto(texto);
        assertEquals(despues.size(), 2);
        assertEquals(despues.get(1).getOficioDof(), antes.get(1).getOficioDof());
        assertEquals(EpisodioAbierto.aTexto(despues), texto);
        assertNull(EpisodioAbierto.aTexto(java.util.Collections.<EpisodioAbierto>emptyList()));
    }

    /** Con el CSV real (no se versiona; la prueba se salta si no está). */
    @Test
    public void csvRealDel31DeOctubre() throws Exception {
        Path csv = Paths.get("docs/ListaNegra/Listado_completo_69-B-Actualizado.csv");
        if (!Files.exists(csv)) {
            throw new SkipException("No está " + csv);
        }
        ListaNegraCsv.Resultado r = ListaNegraCsv.leer(Files.readAllBytes(csv), TipoListaNegra.LISTA_69B);
        Map<String, RnGcListaNegraTbl> porRfc = new HashMap<>();
        for (RnGcListaNegraTbl ln : r.getFilas()) {
            porRfc.put(ln.getRfc(), ln);
        }
        for (String rfc : new String[]{"CZI031211E97", "GIT130517BS6", "MAS0909019S4", "MGS140520TH3",
            "MMP160705P75", "RAS050131EC5", "RTA110526V30", "SPA0405074T9"}) {
            RnGcListaNegraTbl ln = porRfc.get(rfc);
            assertEquals(ln.getSituacionContribuyente(), "Sentencia Favorable", rfc);
            assertTrue(!EpisodioAbierto.deTexto(ln.getEpisodiosAbiertos()).isEmpty(), rfc);
        }
        assertEquals(EpisodioAbierto.deTexto(porRfc.get("RAS050131EC5").getEpisodiosAbiertos()).size(), 2);
        assertEquals(porRfc.get("CACL7806172Y1").getSituacionContribuyente(), "Definitivo");
    }
}
