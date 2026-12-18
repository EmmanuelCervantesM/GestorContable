package mx.com.rocketnegocios.beans;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ejb.EJB;
import javax.ejb.Schedule;
import javax.ejb.Singleton;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.mail.MessagingException;
import mx.com.rocketnegocios.entities.RnGcDocumentosSatEnvioTbl;
import mx.com.rocketnegocios.entities.RnGcDocumentosSatJobTbl;
import mx.com.rocketnegocios.entities.RnGcUsuariosTbl;
import mx.com.rocketnegocios.util.SatDocsAuto.AlmacenDocumentosSat;

/**
 * Envío programado de la Constancia y la Opinión por correo. Cada 5 minutos:
 * <ol>
 * <li>cierra las rondas cuyo lote ya terminó: si ya están todos los documentos
 * elegidos los manda en un solo correo; si no, guarda los listos y agenda otro
 * intento de los que faltan (reglas en {@link PlanEnvioDocumentosSat});</li>
 * <li>manda a la cola de {@link DespachadorDocumentosSat} las programaciones
 * cuya fecha ya llegó.</li>
 * </ol>
 * Las rondas se cierran aquí y no al final del lote para que un reinicio del
 * servidor a mitad de la generación no deje la programación trabada: el lote
 * interrumpido queda en ERROR y la siguiente revisión lo reintenta.
 *
 * <p>Para no saturar las sesiones de Chrome ni que el SAT bloquee la IP, cada
 * revisión manda a lo más {@value #MAX_POR_REVISION} programaciones; las demás
 * esperan a la siguiente.
 */
@Singleton
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class EnvioProgramadoDocumentosSat {

    private static final Logger LOG = Logger.getLogger(EnvioProgramadoDocumentosSat.class.getName());

    static final int MAX_POR_REVISION = EjecutorLotesDocumentosSat.MAX_SESIONES_CHROME;

    /** Cuántas programaciones vencidas se leen por revisión (algunas se saltan si el usuario ya está generando). */
    private static final int MAX_LEIDAS_POR_REVISION = 20;

    private static final String TIPO_PDF = "application/pdf";

    @EJB
    private RnGcDocumentosSatEnvioTblFacade enviosFacade;

    @EJB
    private RnGcDocumentosSatJobTblFacade jobsFacade;

    @EJB
    private DespachadorDocumentosSat despachador;

    @EJB
    private ServicioCorreo correo;

    @Schedule(minute = "*/5", hour = "*", persistent = false)
    public void revisar() {
        try {
            cerrarRondasTerminadas();
        } catch (RuntimeException ex) {
            LOG.log(Level.SEVERE, "Envio programado SAT: fallo el cierre de rondas.", ex);
        }
        try {
            mandarAGenerar(new Date());
        } catch (RuntimeException ex) {
            LOG.log(Level.SEVERE, "Envio programado SAT: fallo el envio a la cola.", ex);
        }
    }

    private void cerrarRondasTerminadas() {
        for (RnGcDocumentosSatEnvioTbl envio : enviosFacade.obtenerEnCurso()) {
            try {
                List<RnGcDocumentosSatJobTbl> trabajos = jobsFacade.obtenerDeLote(envio.getLoteEnCurso());
                if (trabajos.isEmpty()) {
                    LOG.log(Level.WARNING, "Envio programado SAT: el lote {0} no tiene trabajos; se cierra el periodo.", envio.getLoteEnCurso());
                    cerrarPeriodo(envio, "No se pudieron generar los documentos. Se intentará de nuevo en la fecha programada.");
                } else if (PlanEnvioDocumentosSat.loteTerminado(trabajos)) {
                    cerrarRonda(envio, trabajos);
                } else {
                    continue;
                }
                enviosFacade.guardar(envio, envio.getUsuariosId().getId());
            } catch (RuntimeException ex) {
                LOG.log(Level.SEVERE, "Envio programado SAT: no se pudo cerrar la ronda de la programacion " + envio.getId(), ex);
            }
        }
    }

    private void cerrarRonda(RnGcDocumentosSatEnvioTbl envio, List<RnGcDocumentosSatJobTbl> trabajos) {
        if (!envio.isActivo()) {
            soltarListos(envio);
            cerrarPeriodo(envio, "El envío se desactivó mientras se generaban los documentos; no se mandó el correo.");
            return;
        }
        PlanEnvioDocumentosSat.Ronda ronda = PlanEnvioDocumentosSat.evaluar(trabajos);
        List<Integer> listos = PlanEnvioDocumentosSat.separarIds(envio.getListos());
        List<Integer> fallidos = new ArrayList<>();
        for (RnGcDocumentosSatJobTbl trabajo : trabajos) {
            if (trabajo.isListo()) {
                listos.add(trabajo.getId());
            } else {
                fallidos.add(trabajo.getId());
            }
        }
        envio.setListos(PlanEnvioDocumentosSat.unirIds(listos));
        envio.setLoteEnCurso(null);
        // El error no se muestra en pantalla: el sistema lo sigue intentando solo.
        jobsFacade.marcarAvisosVistos(fallidos);
        if (ronda.getReintentar().isEmpty()) {
            intentarEnviar(envio);
            return;
        }
        // Los PDF listos esperan a los demás para ir en un solo correo.
        jobsFacade.cambiarExpiracion(listos, fechaLimiteListos(envio));
        boolean hayQueArreglar = !ronda.getPorArreglar().isEmpty();
        if (hayQueArreglar && !envio.isAvisoArreglo()) {
            envio.setAvisoArreglo(avisarArreglo(envio, ronda.getPorArreglar()));
        }
        programarSiguienteIntento(envio, ronda.getReintentar(), hayQueArreglar);
    }

    /**
     * Agenda el siguiente intento de los tipos que faltan; si ya no cabe antes
     * de la fecha del mes siguiente, cierra el periodo sin correo.
     */
    private void programarSiguienteIntento(RnGcDocumentosSatEnvioTbl envio, List<String> faltan, boolean hayQueArreglar) {
        LocalDateTime siguiente = PlanEnvioDocumentosSat.siguienteIntento(envio.getRonda(), hayQueArreglar, envio.getHora(), LocalDateTime.now());
        if (!PlanEnvioDocumentosSat.dentroDelPeriodo(siguiente, inicioPeriodo(envio))) {
            soltarListos(envio);
            cerrarPeriodo(envio, "No se pudo completar el envío de este mes: el SAT no entregó tu "
                    + CorreoEnvioProgramadoDocumentosSat.nombres(faltan) + ". Se intentará de nuevo en la siguiente fecha.");
            return;
        }
        envio.setPendientes(PlanEnvioDocumentosSat.unir(faltan));
        envio.setSiguienteEnvio(aDate(siguiente));
        envio.setUltimoResultado("Tu " + CorreoEnvioProgramadoDocumentosSat.nombres(faltan)
                + " todavía no sale del SAT; se intentará otra vez el "
                + new SimpleDateFormat("dd/MM 'a las' HH:mm").format(aDate(siguiente))
                + ". Te llegará todo junto en un solo correo.");
    }

    /**
     * Manda en un solo correo los PDF del periodo. Si alguno ya no está, se
     * vuelve a generar; si el correo no sale, se reintenta en una hora sin
     * volver al SAT.
     */
    private void intentarEnviar(RnGcDocumentosSatEnvioTbl envio) {
        List<RnGcDocumentosSatJobTbl> listos = new ArrayList<>();
        List<String> perdidos = new ArrayList<>();
        List<Integer> vigentes = new ArrayList<>();
        for (Integer id : PlanEnvioDocumentosSat.separarIds(envio.getListos())) {
            RnGcDocumentosSatJobTbl trabajo = jobsFacade.find(id);
            if (trabajo != null && trabajo.isListo() && trabajo.getRutaArchivo() != null
                    && Files.isReadable(Paths.get(trabajo.getRutaArchivo()))) {
                listos.add(trabajo);
                vigentes.add(id);
            } else if (trabajo != null) {
                perdidos.add(trabajo.getTipo());
            }
        }
        envio.setListos(PlanEnvioDocumentosSat.unirIds(vigentes));
        if (!perdidos.isEmpty() || listos.isEmpty()) {
            List<String> faltan = perdidos.isEmpty()
                    ? PlanEnvioDocumentosSat.tiposElegidos(envio.isConstancia(), envio.isOpinion()) : perdidos;
            jobsFacade.cambiarExpiracion(vigentes, fechaLimiteListos(envio));
            programarSiguienteIntento(envio, faltan, false);
            return;
        }
        String email = envio.getUsuariosId().getEmail();
        List<String> tipos = new ArrayList<>();
        try {
            List<ServicioCorreo.Adjunto> adjuntos = new ArrayList<>();
            for (RnGcDocumentosSatJobTbl trabajo : listos) {
                tipos.add(trabajo.getTipo());
                adjuntos.add(new ServicioCorreo.Adjunto(
                        CorreoEnvioProgramadoDocumentosSat.nombreArchivo(trabajo.getTipo(), LocalDate.now()),
                        TIPO_PDF, Files.readAllBytes(Paths.get(trabajo.getRutaArchivo()))));
            }
            if (email == null || email.trim().isEmpty()) {
                esperarCorreo(envio, PlanEnvioDocumentosSat.MENSAJE_SIN_CORREO);
                return;
            }
            correo.enviarConAdjuntos(Collections.singletonList(email.trim()), null,
                    CorreoEnvioProgramadoDocumentosSat.asuntoDocumentos(tipos),
                    CorreoEnvioProgramadoDocumentosSat.textoDocumentos(tipos, envio.getDiaMes(), envio.getHora()),
                    adjuntos);
        } catch (IOException | MessagingException ex) {
            LOG.log(Level.SEVERE, "Envio programado SAT: no se pudo mandar el correo de la programacion " + envio.getId(), ex);
            esperarCorreo(envio, "Tus documentos están listos, pero el correo no salió.");
            return;
        }
        jobsFacade.marcarCorreoEnviado(vigentes);
        soltarListos(envio);
        cerrarPeriodo(envio, "Enviado a tu correo el " + new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date()) + ": "
                + CorreoEnvioProgramadoDocumentosSat.nombres(tipos) + ".");
    }

    /** Los documentos están listos pero el correo no salió: se intenta otra vez en una hora. */
    private void esperarCorreo(RnGcDocumentosSatEnvioTbl envio, String motivo) {
        Date siguiente = new Date(System.currentTimeMillis() + 60L * 60_000L);
        jobsFacade.cambiarExpiracion(PlanEnvioDocumentosSat.separarIds(envio.getListos()), fechaLimiteListos(envio));
        envio.setPendientes(null);
        envio.setSiguienteEnvio(siguiente);
        envio.setUltimoResultado(motivo + " Se intentará otra vez a las " + new SimpleDateFormat("HH:mm").format(siguiente) + ".");
    }

    /** Un solo correo con lo que el usuario debe arreglar. @return true si salió. */
    private boolean avisarArreglo(RnGcDocumentosSatEnvioTbl envio, List<RnGcDocumentosSatJobTbl> porArreglar) {
        String email = envio.getUsuariosId().getEmail();
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        try {
            correo.enviar(email.trim(), CorreoEnvioProgramadoDocumentosSat.asuntoArreglo(porArreglar),
                    CorreoEnvioProgramadoDocumentosSat.textoArreglo(porArreglar, envio.getDiaMes(), envio.getHora()));
            return true;
        } catch (MessagingException ex) {
            LOG.log(Level.SEVERE, "Envio programado SAT: no se pudo mandar el aviso de la programacion " + envio.getId(), ex);
            return false;
        }
    }

    /** Los PDF guardados del periodo vuelven a borrarse como cualquier otro. */
    private void soltarListos(RnGcDocumentosSatEnvioTbl envio) {
        jobsFacade.cambiarExpiracion(PlanEnvioDocumentosSat.separarIds(envio.getListos()),
                new Date(System.currentTimeMillis() + AlmacenDocumentosSat.ttlMinutos() * 60_000L));
    }

    /** Hasta cuándo se guardan los PDF del periodo: un día después de que termina. */
    private static Date fechaLimiteListos(RnGcDocumentosSatEnvioTbl envio) {
        return aDate(PlanEnvioDocumentosSat.finDelPeriodo(inicioPeriodo(envio)).plusDays(1));
    }

    private static LocalDateTime inicioPeriodo(RnGcDocumentosSatEnvioTbl envio) {
        Date inicio = envio.getInicioPeriodo() != null ? envio.getInicioPeriodo() : new Date();
        return LocalDateTime.ofInstant(inicio.toInstant(), ZoneId.systemDefault());
    }

    /** Termina el periodo y agenda el del mes siguiente. */
    private void cerrarPeriodo(RnGcDocumentosSatEnvioTbl envio, String resultado) {
        envio.setRonda(0);
        envio.setPendientes(null);
        envio.setLoteEnCurso(null);
        envio.setListos(null);
        envio.setInicioPeriodo(null);
        envio.setAvisoArreglo(false);
        envio.setUltimoEnvio(new Date());
        envio.setUltimoResultado(resultado);
        envio.setSiguienteEnvio(envio.isActivo() ? aDate(PlanEnvioDocumentosSat.siguienteEnvio(
                envio.getDiaMes(), envio.getHora(), LocalDateTime.now())) : null);
    }

    private void mandarAGenerar(Date ahora) {
        int mandados = 0;
        for (RnGcDocumentosSatEnvioTbl envio : enviosFacade.obtenerPorEnviar(ahora, MAX_LEIDAS_POR_REVISION)) {
            if (mandados >= MAX_POR_REVISION) {
                return;
            }
            try {
                if (mandarProgramacion(envio)) {
                    mandados++;
                }
            } catch (RuntimeException ex) {
                LOG.log(Level.SEVERE, "Envio programado SAT: no se pudo mandar a generar la programacion " + envio.getId(), ex);
            }
        }
    }

    /** @return true si quedó un lote en la cola. */
    private boolean mandarProgramacion(RnGcDocumentosSatEnvioTbl envio) {
        RnGcUsuariosTbl usuario = envio.getUsuariosId();
        Integer usuarioId = usuario.getId();
        // Si el usuario está generando a mano, se espera a la siguiente revisión.
        if (!jobsFacade.obtenerActivosDeUsuario(usuarioId).isEmpty()) {
            return false;
        }
        List<String> tipos = PlanEnvioDocumentosSat.tiposElegidos(envio.isConstancia(), envio.isOpinion());
        if (envio.getRonda() == 0) {
            // Empieza el periodo.
            envio.setInicioPeriodo(envio.getSiguienteEnvio());
            envio.setListos(null);
            envio.setAvisoArreglo(false);
        } else {
            // Reintento: solo lo que falta y el usuario sigue queriendo.
            tipos.retainAll(PlanEnvioDocumentosSat.separar(envio.getPendientes()));
        }
        if (tipos.isEmpty()) {
            if (envio.getListos() != null) {
                intentarEnviar(envio);
            } else {
                cerrarPeriodo(envio, envio.getUltimoResultado());
            }
            enviosFacade.guardar(envio, usuarioId);
            return false;
        }
        String lote = null;
        for (String tipo : tipos) {
            RnGcDocumentosSatJobTbl trabajo = despachador.solicitar(usuarioId, tipo);
            if (lote == null) {
                lote = trabajo.getLote();
            } else if (!lote.equals(trabajo.getLote())) {
                LOG.log(Level.WARNING, "Envio programado SAT: la {0} del usuario {1} quedó en otro lote ({2}); solo se sigue el lote {3}.",
                        new Object[]{tipo, usuarioId, trabajo.getLote(), lote});
            }
        }
        envio.setRonda(envio.getRonda() + 1);
        envio.setPendientes(PlanEnvioDocumentosSat.unir(tipos));
        envio.setLoteEnCurso(lote);
        enviosFacade.guardar(envio, usuarioId);
        return true;
    }

    private static Date aDate(LocalDateTime fecha) {
        return Date.from(fecha.atZone(ZoneId.systemDefault()).toInstant());
    }
}
