package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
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
}
