package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudTrabajadorTbl;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesTbl;
import mx.com.rocketnegocios.entities.RnGcTrabajadoresTbl;
import mx.com.rocketnegocios.util.CargaPlantillaNomina.FilaTrabajador;
import mx.com.rocketnegocios.util.CargaPlantillaNomina.Repetido;
import org.testng.annotations.Test;

/** Carga de la plantilla de nómina: filas repetidas, No. empleado numérico, todos los regímenes y tamaño. */
public class CargaPlantillaNominaTest {

    /** Un No. empleado escrito como número en Excel llega como «12.0» y debe ser el trabajador 12. */
    @Test
    public void elNumeroDeEmpleadoEscritoComoNumeroEsElMismo() {
        assertEquals(CargaPlantillaNomina.numeroEmpleado("12.0"), "12");
        assertEquals(CargaPlantillaNomina.numeroEmpleado(" 12 "), "12");
        assertEquals(CargaPlantillaNomina.numeroEmpleado("12"), "12");
        assertEquals(CargaPlantillaNomina.numeroEmpleado(""), "");
    }

    /** Un trabajador en dos filas iguales se junta en un recibo y se avisa. */
    @Test
    public void unTrabajadorEnDosFilasIgualesSeJunta() {
        List<Repetido> repetidos = CargaPlantillaNomina.repetidos(Arrays.asList(
                new FilaTrabajador(17, "12", "JUAN", "PEREZ", "LOPEZ", ""),
                new FilaTrabajador(18, "13", "ANA", "RUIZ", "", ""),
                new FilaTrabajador(19, "12.0", "juan ", "PEREZ", "LOPEZ", "")));

        assertEquals(repetidos.size(), 1);
        Repetido r = repetidos.get(0);
        assertEquals(r.getNumero(), "12");
        assertEquals(r.getFilas(), Arrays.asList(17, 19));
        assertTrue(r.getDiferencias().isEmpty());
        assertEquals(r.aviso(), "No. empleado 12: las filas 17 y 19 se juntaron en un solo recibo.");
    }

    /** Si las filas repetidas no dicen lo mismo, se dice qué cambia para que el usuario decida. */
    @Test
    public void unTrabajadorEnFilasDistintasDiceQueCambia() {
        List<Repetido> repetidos = CargaPlantillaNomina.repetidos(Arrays.asList(
                new FilaTrabajador(17, "12", "JUAN", "PEREZ", "LOPEZ", "100"),
                new FilaTrabajador(18, "12", "JUANA", "PEREZ", "LOPEZ", "100"),
                new FilaTrabajador(20, "12", "JUAN", "PEREZ", "LOPEZ", "250.50")));

        Repetido r = repetidos.get(0);
        assertEquals(r.getFilas(), Arrays.asList(17, 18, 20));
        assertEquals(r.getDiferencias(), Arrays.asList(
                "Nombre: «JUAN» (filas 17, 20), «JUANA» (fila 18)",
                "Monto del recurso propio: «100» (filas 17, 18), «250.50» (fila 20)"));
    }

    /** Sin repetidos no hay nada que avisar. */
    @Test
    public void sinRepetidosNoHayAvisos() {
        assertTrue(CargaPlantillaNomina.repetidos(Arrays.asList(
                new FilaTrabajador(17, "1", "A", "B", "C", ""),
                new FilaTrabajador(18, "2", "A", "B", "C", ""))).isEmpty());
    }

    /** Antes solo se llenaba el recibo con régimen 02 o 09; ahora con cualquiera. */
    @Test
    public void unRegimenDistintoDe02Y09TambienLlenaElRecibo() {
        RnGcTrabajadoresTbl asimilado = new RnGcTrabajadoresTbl();
        asimilado.setTipoPersona("10");
        asimilado.setSdi("500");
        RnGcNomSolicitudesTbl solicitud = new RnGcNomSolicitudesTbl();
        Date pago = new Date();
        RnGcNomSolicitudTrabajadorTbl recibo = new RnGcNomSolicitudTrabajadorTbl();

        CargaPlantillaNomina.llenarRecibo(recibo, asimilado, solicitud, 15, pago);

        assertTrue(recibo.getTrabajadorId() == asimilado);
        assertTrue(recibo.getSolicitudId() == solicitud);
        assertEquals(recibo.getDiasPagados(), Integer.valueOf(15));
        assertEquals(recibo.getFechaPago(), pago);
        assertEquals(recibo.getEstatus(), "A");
        assertNull(recibo.getSdi(), "solo sueldos (02) lleva SDI");
    }

    /** El régimen 02 sigue igual: lleva su SDI. */
    @Test
    public void elRegimen02SigueLlevandoSdi() {
        RnGcTrabajadoresTbl salariado = new RnGcTrabajadoresTbl();
        salariado.setTipoPersona("02");
        salariado.setSdi("500.25");
        RnGcNomSolicitudTrabajadorTbl recibo = new RnGcNomSolicitudTrabajadorTbl();

        CargaPlantillaNomina.llenarRecibo(recibo, salariado, new RnGcNomSolicitudesTbl(), 7, new Date());

        assertEquals(recibo.getSdi(), new BigDecimal("500.25"));
    }

    /** La carga de nómina acepta lo mismo que la de trabajadores (1 MB), no 100 KB. */
    @Test
    public void laCargaDeNominaAceptaArchivosDeHastaUnMega() throws Exception {
        String pagina = new String(Files.readAllBytes(Paths.get("RN_GC/web/serv/rnGcNomNominasTbl/List.xhtml")),
                StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("leerPlantilla}[^>]*sizeLimit=\"(\\d+)\"").matcher(pagina);
        assertTrue(m.find(), "no se encontró el p:fileUpload de la plantilla");
        assertEquals(m.group(1), "1048576");
    }
}
