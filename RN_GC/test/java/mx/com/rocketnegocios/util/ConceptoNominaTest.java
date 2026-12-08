package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;

import org.testng.annotations.Test;

/**
 * Concepto de percepciones, deducciones y otros pagos del XML de nómina: nomina12.xsd lo pide de 1 a
 * 100 caracteres sin «|». Las filas agregadas en el diálogo de edición no traen concepto; entonces va
 * la descripción del catálogo SAT de la clave.
 */
public class ConceptoNominaTest {

    @Test
    public void conConceptoCapturadoVaEse() {
        assertEquals(ConceptoNomina.concepto("  ISR quincenal ", "ISR"), "ISR quincenal");
    }

    @Test
    public void sinConceptoVaLaDescripcionDelCatalogo() {
        assertEquals(ConceptoNomina.concepto(null, "ISR"), "ISR");
        assertEquals(ConceptoNomina.concepto("   ", "Subsidio para el empleo"), "Subsidio para el empleo");
    }

    @Test
    public void respetaElPatronDelXsd() {
        StringBuilder largo = new StringBuilder();
        for (int i = 0; i < 120; i++) {
            largo.append('x');
        }
        assertEquals(ConceptoNomina.concepto(largo.toString(), "ISR").length(), 100);
        assertEquals(ConceptoNomina.concepto("Ayuda | despensa", "X"), "Ayuda   despensa");
    }
}
