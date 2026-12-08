package mx.com.rocketnegocios.util;

import java.io.Serializable;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;

/**
 * Lo que la cuenta captura para el pie de sus recibos de nómina: los horarios de trabajo y las dos
 * leyendas (texto y si se imprimen). Mismas reglas que Usuarios > Editar; al guardar solo se tocan
 * estos seis campos de la cuenta.
 */
public class LeyendasReciboCuenta implements Serializable {

    private static final long serialVersionUID = 1L;

    private String horarioSueldos;
    private String horarioAsimilados;
    private String textoHorasExtras;
    private boolean mostrarHorasExtras;
    private String textoAdeudo;
    private boolean mostrarAdeudo;

    /** Lo que tiene la cuenta; las leyendas sin capturar vienen con el texto sugerido. */
    public LeyendasReciboCuenta(RnGcUsuariosTbl cuenta) {
        horarioSueldos = cuenta.getHorarioSueldos();
        horarioAsimilados = cuenta.getHorarioAsimilados();
        textoHorasExtras = LeyendasRecibo.textoParaEditar(cuenta.getLeyendaHorasExtras(), LeyendasRecibo.SUGERIDA_HORAS_EXTRAS);
        mostrarHorasExtras = !Boolean.FALSE.equals(cuenta.getMostrarLeyendaHorasExtras());
        textoAdeudo = LeyendasRecibo.textoParaEditar(cuenta.getLeyendaAdeudo(), LeyendasRecibo.SUGERIDA_ADEUDO);
        mostrarAdeudo = !Boolean.FALSE.equals(cuenta.getMostrarLeyendaAdeudo());
    }

    /** Pasa lo capturado a la cuenta. Un horario vacío queda vacío y no sale en el recibo. */
    public void aplicarA(RnGcUsuariosTbl cuenta) {
        cuenta.setHorarioSueldos(limpio(horarioSueldos));
        cuenta.setHorarioAsimilados(limpio(horarioAsimilados));
        cuenta.setLeyendaHorasExtras(limpio(textoHorasExtras));
        cuenta.setMostrarLeyendaHorasExtras(mostrarHorasExtras);
        cuenta.setLeyendaAdeudo(limpio(textoAdeudo));
        cuenta.setMostrarLeyendaAdeudo(mostrarAdeudo);
    }

    private static String limpio(String texto) {
        return texto == null || texto.trim().isEmpty() ? null : texto.trim();
    }

    public String getHorarioSueldos() {
        return horarioSueldos;
    }

    public void setHorarioSueldos(String horarioSueldos) {
        this.horarioSueldos = horarioSueldos;
    }

    public String getHorarioAsimilados() {
        return horarioAsimilados;
    }

    public void setHorarioAsimilados(String horarioAsimilados) {
        this.horarioAsimilados = horarioAsimilados;
    }

    public String getTextoHorasExtras() {
        return textoHorasExtras;
    }

    public void setTextoHorasExtras(String textoHorasExtras) {
        this.textoHorasExtras = textoHorasExtras;
    }

    public boolean isMostrarHorasExtras() {
        return mostrarHorasExtras;
    }

    public void setMostrarHorasExtras(boolean mostrarHorasExtras) {
        this.mostrarHorasExtras = mostrarHorasExtras;
    }

    public String getTextoAdeudo() {
        return textoAdeudo;
    }

    public void setTextoAdeudo(String textoAdeudo) {
        this.textoAdeudo = textoAdeudo;
    }

    public boolean isMostrarAdeudo() {
        return mostrarAdeudo;
    }

    public void setMostrarAdeudo(boolean mostrarAdeudo) {
        this.mostrarAdeudo = mostrarAdeudo;
    }
}
