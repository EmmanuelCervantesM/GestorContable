package mx.com.rocketnegocios.beans;

import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * CTR-12.2: la carga del CSV compara y copia los episodios abiertos. A diferencia de los demás
 * campos, si el archivo ya no los trae se borran (el episodio se resolvió).
 */
public class ListaNegraServiceEpisodiosTest {

    private static final String DOS = "12347\tDefinitivo\tDefinitivo\t500-05-2022-5921\t500-05-2022-5921\t10/03/2022\n"
            + "12346\tPresunto\tPresunción\t500-05-2021-26189\t500-05-2021-26189\t15/12/2021";
    private static final String UNO = "12346\tPresunto\tPresunción\t500-05-2021-26189\t500-05-2021-26189\t15/12/2021";

    private static RnGcListaNegraTbl registro(String episodios) {
        RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
        ln.setRfc("RTA110526V30");
        ln.setNombreContribuyente("RECURSOS TECNOLOGICOS APLICADOS REVIEW, S.A. DE C.V.");
        ln.setSituacionContribuyente("Sentencia Favorable");
        ln.setPublicacionDOFsentencia("13/03/2023");
        ln.setEpisodiosAbiertos(episodios);
        return ln;
    }

    @Test
    public void mismosDatosYMismosEpisodiosNoSeToca() {
        assertEquals(ListaNegraService.accion(registro(DOS), registro(DOS)), ListaNegraService.Accion.SIN_CAMBIOS);
    }

    @Test
    public void sinEpisodiosEnNingunLadoNoSeToca() {
        assertEquals(ListaNegraService.accion(registro(null), registro(null)), ListaNegraService.Accion.SIN_CAMBIOS);
    }

    @Test
    public void episodiosNuevosActualizanYSeCopian() {
        RnGcListaNegraTbl fila = registro(DOS);
        RnGcListaNegraTbl guardado = registro(null);

        assertEquals(ListaNegraService.accion(fila, guardado), ListaNegraService.Accion.ACTUALIZAR);
        ListaNegraService.copiarDatos(fila, guardado);
        assertEquals(guardado.getEpisodiosAbiertos(), DOS);
    }

    @Test
    public void unEpisodioQueSeResuelveSeQuita() {
        RnGcListaNegraTbl fila = registro(UNO);
        RnGcListaNegraTbl guardado = registro(DOS);

        assertEquals(ListaNegraService.accion(fila, guardado), ListaNegraService.Accion.ACTUALIZAR);
        ListaNegraService.copiarDatos(fila, guardado);
        assertEquals(guardado.getEpisodiosAbiertos(), UNO);
    }

    @Test
    public void siYaNoHayEpisodiosSeBorran() {
        RnGcListaNegraTbl fila = registro(null);
        RnGcListaNegraTbl guardado = registro(DOS);

        assertEquals(ListaNegraService.accion(fila, guardado), ListaNegraService.Accion.ACTUALIZAR);
        ListaNegraService.copiarDatos(fila, guardado);
        assertNull(guardado.getEpisodiosAbiertos());
    }

    @Test
    public void unCampoVacioDelArchivoSigueConservandoLoGuardado() {
        RnGcListaNegraTbl fila = registro(DOS);
        fila.setPublicacionDOFsentencia(null);
        RnGcListaNegraTbl guardado = registro(DOS);

        assertEquals(ListaNegraService.accion(fila, guardado), ListaNegraService.Accion.SIN_CAMBIOS);
        assertEquals(fila.getPublicacionDOFsentencia(), "13/03/2023");
    }
}
