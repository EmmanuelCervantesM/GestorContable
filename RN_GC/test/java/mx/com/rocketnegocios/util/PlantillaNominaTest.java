package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.testng.annotations.Test;

/** CTR-15.5: los rótulos del encabezado de la plantilla dicen lo que se lee de cada celda. */
public class PlantillaNominaTest {

    private static final String PLANTILLA = "RN_GC/web/resources/Archivos/Plantilla_Nomina.xlsx";

    @Test
    public void rotulosDeD2YD3() throws IOException {
        try (InputStream in = new FileInputStream(PLANTILLA); XSSFWorkbook libro = new XSSFWorkbook(in)) {
            XSSFSheet hoja = libro.getSheetAt(0);

            assertEquals(hoja.getRow(1).getCell(0).getStringCellValue(), "REGISTRO PATRONAL:");
            assertEquals(hoja.getRow(2).getCell(0).getStringCellValue(), "RAZÓN SOCIAL:");
            // El ejemplo de D2 es un registro patronal del IMSS, no un RFC
            assertEquals(ReglasNomina.pareceRfc(hoja.getRow(1).getCell(3).getStringCellValue()), false);
        }
    }

    /** CTR-15.9: la plantilla ofrece las claves de la rev. E (percepciones 054-057, deducciones 108-115). */
    @Test
    public void catalogosConClavesDeLaRevisionE() throws IOException {
        try (InputStream in = new FileInputStream(PLANTILLA); XSSFWorkbook libro = new XSSFWorkbook(in)) {
            XSSFSheet percepciones = libro.getSheet("Percepciones");
            XSSFSheet deducciones = libro.getSheet("Deducciones");

            assertEquals(percepciones.getLastRowNum(), 52);
            assertEquals(percepciones.getRow(49).getCell(5).getStringCellValue(), "54 - Días de descanso laborados");
            assertEquals(percepciones.getRow(52).getCell(5).getStringCellValue().substring(0, 5), "57 - ");
            assertEquals(deducciones.getLastRowNum(), 119);
            assertEquals(deducciones.getRow(112).getCell(5).getStringCellValue(), "108 - Ajuste a días de descanso laborados gravados");
            assertEquals(deducciones.getRow(119).getCell(5).getStringCellValue().substring(0, 6), "115 - ");
        }
    }

    /**
     * La plantilla se descarga sin datos: ni los del encabezado (D2 a D12) ni filas de trabajadores
     * (de la fila 17 en adelante). Traía el registro patronal, la razón social y los empleados de
     * otra cuenta.
     */
    @Test
    public void seDescargaSinDatos() throws IOException {
        try (InputStream in = new FileInputStream(PLANTILLA); XSSFWorkbook libro = new XSSFWorkbook(in)) {
            XSSFSheet hoja = libro.getSheetAt(0);
            List<String> conDato = new ArrayList<>();
            for (int r = 1; r <= 11; r++) {
                agregarSiTieneDato(hoja.getRow(r) == null ? null : hoja.getRow(r).getCell(3), conDato);
            }
            for (int r = 16; r <= hoja.getLastRowNum(); r++) {
                Row fila = hoja.getRow(r);
                if (fila != null) {
                    for (Cell c : fila) {
                        agregarSiTieneDato(c, conDato);
                    }
                }
            }
            assertTrue(conDato.isEmpty(), "celdas con datos: " + conDato);
            assertEquals(hoja.getRow(14).getCell(0).getStringCellValue(), "No. EMPLEADO");
        }
    }

    private static void agregarSiTieneDato(Cell c, List<String> conDato) {
        if (c != null && c.getCellType() != Cell.CELL_TYPE_BLANK
                && !(c.getCellType() == Cell.CELL_TYPE_STRING && c.getStringCellValue().trim().isEmpty())) {
            conDato.add(c.getAddress().formatAsString());
        }
    }

    /** Al descargarla, el encabezado lleva el registro patronal (D2) y el nombre (D3) de la cuenta. */
    @Test
    public void elEncabezadoLlevaLosDatosDeLaCuenta() throws IOException {
        RnGcUsuariosTbl cuenta = new RnGcUsuariosTbl();
        cuenta.setNumeroRegistroPatronal(" Y5412345109 ");
        cuenta.setNombreCompleto("ESCUELA DE PRUEBA");

        byte[] llena = PlantillaNomina.paraCuenta(Files.readAllBytes(Paths.get(PLANTILLA)), cuenta);

        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(llena))) {
            XSSFSheet hoja = libro.getSheetAt(0);
            assertEquals(hoja.getRow(1).getCell(3).getStringCellValue(), "Y5412345109");
            assertEquals(hoja.getRow(2).getCell(3).getStringCellValue(), "ESCUELA DE PRUEBA");
            assertEquals(hoja.getRow(16).getCell(0) == null ? "" : hoja.getRow(16).getCell(0).toString(), "");
            assertEquals(libro.getNumberOfSheets(), 5);
        }
    }

    /** Una cuenta sin registro patronal (solo asimilados) deja D2 vacío; sin cuenta, la plantilla queda igual. */
    @Test
    public void sinRegistroPatronalD2QuedaVacio() throws IOException {
        RnGcUsuariosTbl cuenta = new RnGcUsuariosTbl();
        cuenta.setNombreCompleto("ESCUELA SIN IMSS");
        byte[] original = Files.readAllBytes(Paths.get(PLANTILLA));

        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(PlantillaNomina.paraCuenta(original, cuenta)))) {
            Cell d2 = libro.getSheetAt(0).getRow(1).getCell(3);
            assertTrue(d2 == null || d2.toString().isEmpty(), "D2 debe quedar vacío");
            assertEquals(libro.getSheetAt(0).getRow(2).getCell(3).getStringCellValue(), "ESCUELA SIN IMSS");
        }
        assertTrue(PlantillaNomina.paraCuenta(original, null) == original, "sin cuenta se regresa la misma plantilla");
    }

    /** La columna J recibe el monto del recurso propio (nómina de gobierno con ingresos mixtos). */
    @Test
    public void laColumnaJEsElMontoDelRecursoPropio() throws IOException {
        try (InputStream in = new FileInputStream(PLANTILLA); XSSFWorkbook libro = new XSSFWorkbook(in)) {
            assertTrue(libro.getSheetAt(0).getRow(15).getCell(9).getStringCellValue().startsWith("MONTO RECURSO PROPIO"));
        }
    }

    /** D12 solo se pide a la cuenta de gobierno; a la privada no se le revisa ni se guarda. */
    @Test
    public void elOrigenDelRecursoSoloParaGobierno() {
        assertEquals(PlantillaNomina.errorOrigen(false, "", false), null);
        assertEquals(PlantillaNomina.errorOrigen(false, "Cualquier cosa", false), null);
        assertEquals(PlantillaNomina.errorOrigen(true, "", false), "La celda D12 (origen del recurso) está vacía; la cuenta es de gobierno (SNCF).");
        assertEquals(PlantillaNomina.errorOrigen(true, "Otro", false), "El valor 'Otro' en la celda D12 no existe en el catálogo de origen del recurso.");
        assertEquals(PlantillaNomina.errorOrigen(true, "Ingresos mixtos", true), null);
    }

    /** Con ingresos mixtos, cada trabajador lleva su monto en J; sin IM, J debe ir vacía. */
    @Test
    public void elMontoDelRecursoPropioPorFila() {
        assertEquals(PlantillaNomina.errorMontoRecursoPropio(true, "", 17), "Fila 17: con ingresos mixtos falta el monto del recurso propio (columna J).");
        assertEquals(PlantillaNomina.errorMontoRecursoPropio(true, "abc", 17), "Fila 17: el monto del recurso propio (columna J) debe ser numérico.");
        assertEquals(PlantillaNomina.errorMontoRecursoPropio(true, "1500.50", 17), null);
        assertEquals(PlantillaNomina.errorMontoRecursoPropio(false, "", 17), null);
        assertEquals(PlantillaNomina.errorMontoRecursoPropio(false, "10", 18), "Fila 18: el monto del recurso propio (columna J) solo va con ingresos mixtos.");
    }
}
