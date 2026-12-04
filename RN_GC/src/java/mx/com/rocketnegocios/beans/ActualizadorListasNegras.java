package mx.com.rocketnegocios.beans;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.Asynchronous;
import javax.ejb.ConcurrencyManagement;
import javax.ejb.ConcurrencyManagementType;
import javax.ejb.EJB;
import javax.ejb.Lock;
import javax.ejb.LockType;
import javax.ejb.Schedule;
import javax.ejb.Singleton;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import mx.com.rocketnegocios.entities.RnGcListaNegraRevisionTbl;
import mx.com.rocketnegocios.util.listanegra.DescargaSat;
import mx.com.rocketnegocios.util.listanegra.ListaNegraCsv;
import mx.com.rocketnegocios.util.listanegra.TipoListaNegra;

/**
 * CTR-12 (S13): actualización automática de las listas negras y cruce con los CFDI.
 * <ul>
 * <li>DOF (49 Bis X): cada hora revisa los días pendientes, del más reciente al más antiguo,
 * desde el 01/01/2026 (entrada en vigor de la fracción X). Un día queda cerrado cuando se
 * revisó sin error después de que terminó; los días con error se reintentan hasta
 * {@link #MAX_INTENTOS} veces.</li>
 * <li>CSV del SAT (69-B y 69-B Bis): una vez al día compara el ETag y solo baja y carga el
 * archivo si cambió. La carga manual sigue disponible.</li>
 * <li>CFDI: cada hora cruza los CFDI creados o modificados desde la pasada anterior; la
 * primera vez revisa todo el histórico.</li>
 * </ul>
 * Cada paso corre en su propia transacción (los métodos del servicio), así un día o un
 * archivo que falla no deshace lo demás. Las cargas quedan con creadoPor = 0 (sistema).
 */
@Singleton
@ConcurrencyManagement(ConcurrencyManagementType.CONTAINER)
@Lock(LockType.WRITE)
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class ActualizadorListasNegras {

    private static final Logger LOG = Logger.getLogger(ActualizadorListasNegras.class.getName());

    public static final int USUARIO_SISTEMA = 0;
    /** Se reintenta hasta 3 veces y al 3er fallo se avisa al administrador. */
    public static final int MAX_INTENTOS = 3;
    static final int DIAS_POR_PASADA = 15;
    /** Un listado nuevo con menos de esta fracción de los registros vigentes no se carga. */
    static final double MINIMO_REGISTROS = 0.5;

    @EJB
    private ListaNegraService servicio;
    @EJB
    private CorreoAvisosListaNegra correoAvisos;

    @Schedule(minute = "15", hour = "*", persistent = false)
    public void revisarDof() {
        revisarDof(false);
    }

    /** Con forzar, también los días que ya agotaron sus intentos ("Revisar ahora"). */
    private void revisarDof(boolean forzar) {
        Date inicioRevision = new Date();
        int avisos = 0;
        Date hoy = inicioDelDia(new Date());
        Date inicio = inicioDof();
        Map<String, RnGcListaNegraRevisionTbl> revisiones = servicio.revisionesDof(inicio);
        SimpleDateFormat clave = new SimpleDateFormat("yyyy-MM-dd");
        List<Date> pendientes = diasPendientes(inicio, hoy, revisiones, forzar);
        for (Date fecha : pendientes) {
            try {
                ListaNegraService.Resumen49BisX r = servicio.importar49BisX(fecha, USUARIO_SISTEMA);
                avisos += r.getAvisos();
                List<String> partes = new ArrayList<>(r.getCargados());
                partes.addAll(r.getOmitidos());
                partes.addAll(r.getErrores());
                registrar(RnGcListaNegraRevisionTbl.FUENTE_DOF, fecha,
                        r.getErrores().isEmpty() ? RnGcListaNegraRevisionTbl.OK : RnGcListaNegraRevisionTbl.ERROR, null,
                        partes.isEmpty() ? "Sin oficios de 49 Bis X." : String.join(" ", partes)
                        + (r.getAvisos() > 0 ? " Avisos: " + r.getAvisos() + "." : ""));
            } catch (Exception ex) {
                LOG.log(Level.WARNING, "CTR-12: falló la revisión del DOF del " + clave.format(fecha), ex);
                registrarError(RnGcListaNegraRevisionTbl.FUENTE_DOF, fecha, ex);
            }
        }
        if (avisos > 0) {
            correoAvisos.enviarResumenes(inicioRevision);
        }
    }

    @Schedule(minute = "30", hour = "6", persistent = false)
    public void revisarCsvSat() {
        for (TipoListaNegra tipo : TipoListaNegra.values()) {
            if (tipo.getUrlCsv() != null) {
                revisarCsv(tipo);
            }
        }
    }

    /** Reintenta cada hora los CSV del SAT cuya última revisión falló y aún tienen intentos. */
    @Schedule(minute = "40", hour = "*", persistent = false)
    public void reintentarCsvSat() {
        for (TipoListaNegra tipo : TipoListaNegra.values()) {
            if (tipo.getUrlCsv() != null && reintentar(servicio.revision(RnGcListaNegraRevisionTbl.fuenteCsv(tipo.getEtiqueta())))) {
                revisarCsv(tipo);
            }
        }
    }

    /** Una revisión sin fecha (CSV) se reintenta si su último resultado fue ERROR y le quedan intentos. */
    static boolean reintentar(RnGcListaNegraRevisionTbl r) {
        return r != null && RnGcListaNegraRevisionTbl.ERROR.equals(r.getEstado()) && r.getIntentos() < MAX_INTENTOS;
    }

    private void revisarCsv(TipoListaNegra tipo) {
        String fuente = RnGcListaNegraRevisionTbl.fuenteCsv(tipo.getEtiqueta());
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        try {
            DescargaSat.Cabecera cab = DescargaSat.cabecera(tipo.getUrlCsv());
            String publicado = cab.getUltimaModificacion() != null ? f.format(cab.getUltimaModificacion()) : "sin fecha";
            RnGcListaNegraRevisionTbl previa = servicio.revision(fuente);
            if (previa != null && RnGcListaNegraRevisionTbl.OK.equals(previa.getEstado())
                    && cab.getEtag() != null && cab.getEtag().equals(previa.getMarca())) {
                registrar(fuente, null, RnGcListaNegraRevisionTbl.OK, null,
                        "Sin cambios; el archivo del SAT es el publicado el " + publicado + ".");
                return;
            }
            ListaNegraCsv.Resultado lectura = ListaNegraCsv.leer(DescargaSat.bajar(tipo.getUrlCsv()), tipo);
            if (lectura.getError() != null) {
                registrar(fuente, null, RnGcListaNegraRevisionTbl.ERROR, null, lectura.getError());
                return;
            }
            long vigentes = servicio.contarActivos(tipo);
            if (lectura.getFilas().size() < vigentes * MINIMO_REGISTROS) {
                // Un archivo cortado marcaría como "no aparece" a casi toda la lista; mejor esperar al siguiente.
                // Se comparan RFC contra RFC: contarActivos no cuenta los publicados sin RFC.
                registrar(fuente, null, RnGcListaNegraRevisionTbl.ERROR, null,
                        "El archivo publicado el " + publicado + " trae " + lectura.getFilas().size()
                        + " RFC y hay " + vigentes + " vigentes; no se cargó.");
                return;
            }
            // La publicación es la del título del CSV ("Información actualizada al ..."); si no la trae,
            // la fecha en que el SAT subió el archivo.
            Date fechaPublicacion = lectura.getActualizadoAl() != null ? lectura.getActualizadoAl()
                    : cab.getUltimaModificacion() != null ? cab.getUltimaModificacion() : new Date();
            String folio = lectura.getActualizadoAl() != null ? ListaNegraCsv.folio(tipo, lectura.getActualizadoAl())
                    : "SAT " + tipo.getEtiqueta() + " " + publicado;
            Date inicioCarga = new Date();
            ListaNegraService.Resumen r = servicio.importar(tipo, lectura.getFilas(), lectura.getSinRfc(), USUARIO_SISTEMA,
                    folio, fechaPublicacion, true);
            if (!r.isConfirmada()) {
                // Sin la marca del archivo, para que el reintento lo vuelva a bajar y cargar.
                registrar(fuente, null, RnGcListaNegraRevisionTbl.ERROR, null,
                        "La carga del archivo publicado el " + publicado + " (" + lectura.getFilas().size()
                        + " RFC) se revirtió y no se guardó nada; la transacción no se confirmó (posible timeout).");
                return;
            }
            registrar(fuente, null, RnGcListaNegraRevisionTbl.OK, cab.getEtag(),
                    "Cargado el archivo publicado el " + publicado + ": " + lectura.getFilas().size() + " RFC ("
                    + r.getNuevos() + " nuevos, " + r.getActualizados() + " actualizados, " + r.getSinCambios()
                    + " sin cambios, " + r.getCorregidos() + " con Ñ o acentos corregidos, " + r.getCambiosEstado() + " con cambio de estado, " + r.getBajas()
                    + " ya no aparecen), " + r.getSinRfc() + " sin RFC publicado por el SAT. " + lectura.getErrores().size()
                    + " registros con error. Avisos: " + r.getAvisos() + ".");
            if (r.getAvisos() > 0) {
                correoAvisos.enviarResumenes(inicioCarga);
            }
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "CTR-12: falló la revisión del CSV " + tipo.getEtiqueta(), ex);
            registrarError(fuente, null, ex);
        }
    }

    @Schedule(minute = "45", hour = "*", persistent = false)
    public void cruzarCfdiNuevos() {
        Date inicio = new Date();
        try {
            RnGcListaNegraRevisionTbl previa = servicio.revision(RnGcListaNegraRevisionTbl.FUENTE_CFDI);
            Date desde = previa != null && previa.getMarca() != null ? new Date(Long.parseLong(previa.getMarca())) : new Date(0);
            int avisos = servicio.cruzarCfdiDesde(desde);
            if (avisos > 0) {
                correoAvisos.enviarResumenes(inicio);
            }
            registrar(RnGcListaNegraRevisionTbl.FUENTE_CFDI, null, RnGcListaNegraRevisionTbl.OK,
                    String.valueOf(inicio.getTime()), (desde.getTime() == 0 ? "Histórico completo" : "CFDI desde "
                    + new SimpleDateFormat("dd/MM/yyyy HH:mm").format(desde)) + ". Avisos: " + avisos + ".");
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "CTR-12: falló el cruce de listas negras con CFDI", ex);
            registrarError(RnGcListaNegraRevisionTbl.FUENTE_CFDI, null, ex);
        }
    }

    /** Botón "Revisar ahora" del administrador: corre todo en segundo plano. */
    @Asynchronous
    public void revisarTodo() {
        revisarCsvSat();
        revisarDof(true);
        cruzarCfdiNuevos();
    }

    /**
     * Guarda la revisión y, si es el fallo número {@link #MAX_INTENTOS} seguido, avisa a los
     * administradores por correo (en pantalla lo ven en la bitácora de la actualización).
     */
    private void registrar(String fuente, Date fecha, String estado, String marca, String mensaje) {
        RnGcListaNegraRevisionTbl r = servicio.registrarRevision(fuente, fecha, estado, marca, mensaje);
        if (RnGcListaNegraRevisionTbl.ERROR.equals(estado) && r.getIntentos() == MAX_INTENTOS) {
            correoAvisos.avisarFalloAdministradores(r);
        }
    }

    private void registrarError(String fuente, Date fecha, Exception ex) {
        try {
            registrar(fuente, fecha, RnGcListaNegraRevisionTbl.ERROR, null,
                    ex.getClass().getSimpleName() + ": " + ex.getMessage());
        } catch (Exception otra) {
            LOG.log(Level.SEVERE, "CTR-12: no se pudo guardar la revisión de " + fuente, otra);
        }
    }

    /**
     * Un día está pendiente si nunca se revisó, si falló y le quedan intentos, o si la última
     * revisión sin error fue antes de que terminara el día (aún podía salir la edición vespertina).
     */
    static boolean pendiente(RnGcListaNegraRevisionTbl r, Date dia) {
        if (r == null) {
            return true;
        }
        if (RnGcListaNegraRevisionTbl.ERROR.equals(r.getEstado())) {
            return r.getIntentos() < MAX_INTENTOS;
        }
        Calendar fin = Calendar.getInstance();
        fin.setTime(dia);
        fin.add(Calendar.DAY_OF_MONTH, 1);
        return r.getFechaRevision().before(fin.getTime());
    }

    /**
     * Días del DOF por revisar, del más viejo al más nuevo (la revisión va hacia adelante). Hoy
     * siempre entra si está pendiente, aunque haya atrasados (la vespertina sale por la tarde). Sin
     * forzar, a lo más {@link #DIAS_POR_PASADA} atrasados por pasada; con forzar ("Revisar ahora"),
     * todos, incluidos los que ya agotaron sus intentos.
     */
    static List<Date> diasPendientes(Date inicio, Date hoy, Map<String, RnGcListaNegraRevisionTbl> revisiones, boolean forzar) {
        SimpleDateFormat clave = new SimpleDateFormat("yyyy-MM-dd");
        List<Date> pendientes = new ArrayList<>();
        Calendar dia = Calendar.getInstance();
        dia.setTime(inicio);
        while (dia.getTime().before(hoy) && (forzar || pendientes.size() < DIAS_POR_PASADA)) {
            RnGcListaNegraRevisionTbl r = revisiones.get(clave.format(dia.getTime()));
            if (pendiente(r, dia.getTime()) || (forzar && RnGcListaNegraRevisionTbl.ERROR.equals(r.getEstado()))) {
                pendientes.add(dia.getTime());
            }
            dia.add(Calendar.DAY_OF_MONTH, 1);
        }
        RnGcListaNegraRevisionTbl deHoy = revisiones.get(clave.format(hoy));
        if (pendiente(deHoy, hoy) || (forzar && RnGcListaNegraRevisionTbl.ERROR.equals(deHoy.getEstado()))) {
            pendientes.add(hoy);
        }
        return pendientes;
    }

    static Date inicioDof() {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(2026, Calendar.JANUARY, 1);
        return cal.getTime();
    }

    private static Date inicioDelDia(Date d) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(d);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }
}
