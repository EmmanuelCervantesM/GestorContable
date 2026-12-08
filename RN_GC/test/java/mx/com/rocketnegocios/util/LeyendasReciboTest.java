package mx.com.rocketnegocios.util;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import org.testng.annotations.Test;

/**
 * Leyendas del recibo de nómina por cuenta: salen con el texto sugerido mientras la cuenta no lo
 * cambie, con el texto que capture si lo cambia, y no salen si la cuenta las apaga.
 */
public class LeyendasReciboTest {

    @Test
    public void sinCapturarSalenLasSugeridas() {
        RnGcUsuariosTbl cuenta = new RnGcUsuariosTbl();
        assertEquals(LeyendasRecibo.horasExtras(cuenta), "HORAS EXTRAS TRABAJADAS EN EL PERIODO: NINGUNA.");
        assertEquals(LeyendasRecibo.adeudo(cuenta), "NO SE ME ADEUDAN HORAS EXTRAS, NI ALGÚN OTRA CANTIDAD POR CONCEPTO DE INGRESOS.");
    }

    @Test
    public void sinCuentaSalenLasSugeridas() {
        assertEquals(LeyendasRecibo.horasExtras(null), LeyendasRecibo.SUGERIDA_HORAS_EXTRAS);
        assertEquals(LeyendasRecibo.adeudo(null), LeyendasRecibo.SUGERIDA_ADEUDO);
    }

    @Test
    public void conTextoEditadoSaleEseTexto() {
        RnGcUsuariosTbl cuenta = new RnGcUsuariosTbl();
        cuenta.setLeyendaHorasExtras("  HORAS EXTRAS: LAS DEL CONTRATO.  ");
        cuenta.setLeyendaAdeudo("SIN ADEUDOS.");
        assertEquals(LeyendasRecibo.horasExtras(cuenta), "HORAS EXTRAS: LAS DEL CONTRATO.");
        assertEquals(LeyendasRecibo.adeudo(cuenta), "SIN ADEUDOS.");
    }

    @Test
    public void conTextoEnBlancoSaleLaSugerida() {
        RnGcUsuariosTbl cuenta = new RnGcUsuariosTbl();
        cuenta.setLeyendaHorasExtras("   ");
        cuenta.setLeyendaAdeudo("");
        assertEquals(LeyendasRecibo.horasExtras(cuenta), LeyendasRecibo.SUGERIDA_HORAS_EXTRAS);
        assertEquals(LeyendasRecibo.adeudo(cuenta), LeyendasRecibo.SUGERIDA_ADEUDO);
    }

    @Test
    public void apagadasNoSalen() {
        RnGcUsuariosTbl cuenta = new RnGcUsuariosTbl();
        cuenta.setLeyendaHorasExtras("HORAS EXTRAS: NINGUNA.");
        cuenta.setMostrarLeyendaHorasExtras(false);
        cuenta.setMostrarLeyendaAdeudo(false);
        assertNull(LeyendasRecibo.horasExtras(cuenta));
        assertNull(LeyendasRecibo.adeudo(cuenta));
    }

    /** La ventana de Timbrar Nómina abre con lo que tiene la cuenta, o con lo sugerido si no tiene nada. */
    @Test
    public void elFormularioDeLaCuentaAbreConLoSugerido() {
        LeyendasReciboCuenta form = new LeyendasReciboCuenta(new RnGcUsuariosTbl());

        assertEquals(form.getTextoHorasExtras(), LeyendasRecibo.SUGERIDA_HORAS_EXTRAS);
        assertEquals(form.getTextoAdeudo(), LeyendasRecibo.SUGERIDA_ADEUDO);
        assertEquals(form.isMostrarHorasExtras(), true);
        assertEquals(form.isMostrarAdeudo(), true);
        assertNull(form.getHorarioSueldos());
    }

    /** Guardar desde Timbrar Nómina cambia solo horarios y leyendas; la contraseña queda igual. */
    @Test
    public void guardarCambiaSoloHorariosYLeyendas() {
        RnGcUsuariosTbl cuenta = new RnGcUsuariosTbl();
        cuenta.setContrasenia("hash-guardado");
        cuenta.setHorarioAsimilados("9 A 18");
        LeyendasReciboCuenta form = new LeyendasReciboCuenta(cuenta);
        form.setHorarioSueldos("  LUNES A VIERNES 9 A 18  ");
        form.setHorarioAsimilados("   ");
        form.setTextoHorasExtras(" SIN HORAS EXTRAS. ");
        form.setMostrarAdeudo(false);

        form.aplicarA(cuenta);

        assertEquals(cuenta.getContrasenia(), "hash-guardado");
        assertEquals(cuenta.getHorarioSueldos(), "LUNES A VIERNES 9 A 18");
        assertNull(cuenta.getHorarioAsimilados(), "vacío = no sale en el recibo");
        assertEquals(LeyendasRecibo.horasExtras(cuenta), "SIN HORAS EXTRAS.");
        assertNull(LeyendasRecibo.adeudo(cuenta));
    }
}
