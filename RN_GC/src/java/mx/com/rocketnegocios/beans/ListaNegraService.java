package mx.com.rocketnegocios.beans;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.Resource;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.transaction.Status;
import javax.transaction.Synchronization;
import javax.transaction.TransactionSynchronizationRegistry;
import mx.com.rocketnegocios.entities.RnGcListaNegraAvisoTbl;
import mx.com.rocketnegocios.entities.RnGcListaNegraDofTbl;
import mx.com.rocketnegocios.entities.RnGcListaNegraRevisionTbl;
import mx.com.rocketnegocios.entities.RnGcListaNegraTbl;
import mx.com.rocketnegocios.entities.RnGcPersonasTbl;
import mx.com.rocketnegocios.entities.RnGcTipoListaNegraTbl;
import mx.com.rocketnegocios.util.listanegra.CoincidenciaListaNegra;
import mx.com.rocketnegocios.util.listanegra.EpisodioAbierto;
import mx.com.rocketnegocios.util.listanegra.DofHttp;
import mx.com.rocketnegocios.util.listanegra.DofParser;
import mx.com.rocketnegocios.util.listanegra.EnlaceDof;
import mx.com.rocketnegocios.util.listanegra.ListaNegraCsv;
import mx.com.rocketnegocios.util.listanegra.SemaforoListaNegra;
import mx.com.rocketnegocios.util.listanegra.TipoListaNegra;

/**
 * CTR-12: carga de listas negras (CSV del SAT para 69-B / 69-B Bis, oficios del DOF para
 * 49 Bis X), cruce contra clientes y proveedores, ligas al DOF y avisos de cambio de estado.
 */
@Stateless
public class ListaNegraService {

    private static final Logger LOG = Logger.getLogger(ListaNegraService.class.getName());
    private static final int LOTE = 500;

    @PersistenceContext(unitName = "RN_GCPU")
    private EntityManager em;

    @Resource
    private TransactionSynchronizationRegistry registroTx;

    /** Resultado de una carga. */
    public static class Resumen {

        /** True solo si la transacción de la carga se confirmó (la escribe {@link #vigilar}). */
        private volatile boolean confirmada;

        private int nuevos;
        private int actualizados;
        private int sinCambios;
        private int corregidos;
        private int cambiosEstado;
        private int bajas;
        private int avisos;
        private int sinRfc;

        public int getNuevos() {
            return nuevos;
        }

        public int getActualizados() {
            return actualizados;
        }

        public int getSinCambios() {
            return sinCambios;
        }

        /** Registros que solo cambiaron porque tenían caracteres dañados (Ñ, acentos) y el archivo los trae bien. */
        public int getCorregidos() {
            return corregidos;
        }

        public int getCambiosEstado() {
            return cambiosEstado;
        }

        /** RFC que dejaron de venir en esta carga (se marcan; los que ya estaban marcados no cuentan). */
        public int getBajas() {
            return bajas;
        }

        public int getAvisos() {
            return avisos;
        }

        /** Contribuyentes que el SAT publica sin RFC ({@code XXXXXXXXXXXX}); se guardan con RFC vacío. */
        public int getSinRfc() {
            return sinRfc;
        }

        /**
         * True si la carga quedó guardada. GlassFish revierte sin lanzar excepción la transacción
         * que excede su timeout, así que regresar de importar no basta para saber que se guardó.
         */
        public boolean isConfirmada() {
            return confirmada;
        }
    }

    /** Resultado de revisar el 49 Bis X en una fecha del DOF. */
    public static class Resumen49BisX {

        private final List<String> cargados = new ArrayList<>();
        private final List<String> omitidos = new ArrayList<>();
        private final List<String> errores = new ArrayList<>();
        private int registros;
        private int avisos;
        /** Registros vigentes de 69-B y 69-B Bis, leídos al primer oficio del 69-B del día. */
        private transient List<RnGcListaNegraTbl> vigentes69B;

        public List<String> getCargados() {
            return cargados;
        }

        public List<String> getOmitidos() {
            return omitidos;
        }

        public List<String> getErrores() {
            return errores;
        }

        public int getRegistros() {
            return registros;
        }

        public int getAvisos() {
            return avisos;
        }
    }

    private static class Cambio {

        final String rfc;
        final String anterior;
        final String nuevo;

        Cambio(String rfc, String anterior, String nuevo) {
            this.rfc = rfc;
            this.anterior = anterior;
            this.nuevo = nuevo;
        }
    }

    // ------------------------------------------------------------------ carga

    /**
     * Carga una lista dejando un registro vigente por RFC: los RFC nuevos se insertan, los que
     * ya existían en la misma lista se actualizan solo si cambió algún dato (los que vienen
     * igual no se tocan y se quedan en la publicación donde entraron o cambiaron por última
     * vez; si la carga no trae nada nuevo ni cambiado, no se crea publicación) y, si {@code listadoCompleto}
     * (un CSV completo del SAT), los RFC que ya no vienen en el archivo no se inactivan: siguen
     * vigentes con su último estado y quedan marcados con {@code noApareceDesde} (si vuelven a
     * venir, se les quita la marca). Cada entrada, cambio de estado o salida genera un aviso para
     * los usuarios que tienen ese RFC como cliente o proveedor.
     */
    public Resumen importar(TipoListaNegra tipo, List<RnGcListaNegraTbl> filas, int idUsuario,
            String folio, Date fechaPublicacion, boolean listadoCompleto) {
        return importar(tipo, filas, null, idUsuario, folio, fechaPublicacion, listadoCompleto);
    }

    /**
     * Igual que la otra, con los contribuyentes que el SAT publica sin RFC ({@code sinRfc}, de
     * {@link ListaNegraCsv.Resultado#getSinRfc()}; null para no tocarlos). Se guardan con RFC
     * vacío y, en un listado completo, cada carga los reemplaza comparando nombre y situación (ver
     * {@link #reemplazarSinRfc}). No entran al cruce por RFC, ni al cálculo de los que ya no
     * aparecen, ni a los avisos.
     */
    public Resumen importar(TipoListaNegra tipo, List<RnGcListaNegraTbl> filas, List<RnGcListaNegraTbl> sinRfc,
            int idUsuario, String folio, Date fechaPublicacion, boolean listadoCompleto) {
        Resumen resumen = new Resumen();
        registroTx.registerInterposedSynchronization(vigilar(resumen));
        Date ahora = new Date();
        RnGcTipoListaNegraTbl cabecera = new RnGcTipoListaNegraTbl();
        cabecera.setTipoLista(tipo.getEtiqueta());
        cabecera.setFolioPublicacion(folio);
        cabecera.setFechaPublicacion(fechaPublicacion);
        cabecera.setCreadoPor(idUsuario);
        cabecera.setFechaCreacion(ahora);
        cabecera.setUltimaActualizacionPor(idUsuario);
        cabecera.setUltimaFechaActualizacion(ahora);
        cabecera.setEstado("A");
        em.persist(cabecera);
        em.flush();

        Map<String, RnGcListaNegraTbl> actuales = new HashMap<>();
        List<RnGcListaNegraTbl> guardadosSinRfc = new ArrayList<>();
        for (RnGcListaNegraTbl ln : em.createNamedQuery("RnGcListaNegraTbl.findActivosByTipoLista", RnGcListaNegraTbl.class)
                .setParameter("tipoLista", tipo.getEtiqueta()).getResultList()) {
            String rfc = ListaNegraCsv.limpiarRfc(ln.getRfc());
            if (rfc.isEmpty()) {
                guardadosSinRfc.add(ln); // publicado por el SAT sin RFC: se reemplaza aparte
            } else if (actuales.containsKey(rfc)) {
                inactivar(ln, idUsuario, ahora); // duplicado que dejó una carga anterior
            } else {
                actuales.put(rfc, ln);
            }
        }

        List<Cambio> cambios = new ArrayList<>();
        Set<String> enArchivo = new HashSet<>();
        int pendientes = 0;
        for (RnGcListaNegraTbl fila : filas) {
            String rfc = fila.getRfc();
            enArchivo.add(rfc);
            RnGcListaNegraTbl actual = actuales.get(rfc);
            Accion accion = actual == null ? null : accion(fila, actual);
            if (actual == null) {
                insertar(fila, cabecera, idUsuario, ahora);
                resumen.nuevos++;
                cambios.add(new Cambio(rfc, null, fila.getSituacionContribuyente()));
            } else if (accion == Accion.SIN_CAMBIOS) {
                resumen.sinCambios++;
            } else if (accion == Accion.CORREGIR) {
                // no es un cambio de la publicación: se queda en su cabecera y no genera aviso
                copiarDatos(fila, actual);
                actual.setUltimaActualizacionPor(idUsuario);
                actual.setUltimaFechaActualizacion(ahora);
                resumen.corregidos++;
            } else {
                String anterior = actual.getSituacionContribuyente();
                copiarDatos(fila, actual);
                actual.setNoApareceDesde(null); // si no venía en la carga anterior, ya volvió
                actual.setIdTipoLista(cabecera);
                actual.setUltimaActualizacionPor(idUsuario);
                actual.setUltimaFechaActualizacion(ahora);
                resumen.actualizados++;
                if (!Objects.equals(normal(anterior), normal(fila.getSituacionContribuyente()))) {
                    resumen.cambiosEstado++;
                    cambios.add(new Cambio(rfc, anterior, fila.getSituacionContribuyente()));
                }
            }
            if (++pendientes % LOTE == 0) {
                em.flush();
            }
        }
        int sinRfcNuevos = 0;
        if (listadoCompleto) {
            for (Map.Entry<String, RnGcListaNegraTbl> e : actuales.entrySet()) {
                // siguen vigentes; solo se marcan y se avisa la primera vez que faltan
                if (!enArchivo.contains(e.getKey()) && marcarNoAparece(e.getValue(), ahora)) {
                    e.getValue().setUltimaActualizacionPor(idUsuario);
                    e.getValue().setUltimaFechaActualizacion(ahora);
                    cambios.add(new Cambio(e.getKey(), e.getValue().getSituacionContribuyente(), null));
                    resumen.bajas++;
                }
            }
        }
        if (listadoCompleto && sinRfc != null) {
            ReemplazoSinRfc reemplazo = reemplazarSinRfc(sinRfc, guardadosSinRfc);
            for (RnGcListaNegraTbl fila : reemplazo.nuevos) {
                fila.setRfc("");
                insertar(fila, cabecera, idUsuario, ahora);
                sinRfcNuevos++;
            }
            for (RnGcListaNegraTbl ln : reemplazo.sobran) {
                inactivar(ln, idUsuario, ahora); // ya no viene en el archivo; no es una salida de RFC
            }
            resumen.sinRfc = sinRfc.size();
        }
        if (resumen.nuevos == 0 && resumen.actualizados == 0 && sinRfcNuevos == 0) {
            em.remove(cabecera); // ningún registro apunta a ella
        }
        em.flush();
        resumen.avisos = generarAvisos(tipo, cambios, ahora);
        Set<String> entraron = new HashSet<>();
        for (Cambio c : cambios) {
            if (c.nuevo != null && SemaforoListaNegra.vigente(c.nuevo)) {
                entraron.add(c.rfc);
            }
        }
        resumen.avisos += cruzarCfdiDeRfcs(entraron, ahora);
        return resumen;
    }

    /** Anota en el resumen si la transacción de la carga se confirmó o se revirtió. */
    static Synchronization vigilar(Resumen resumen) {
        return new Synchronization() {
            @Override
            public void beforeCompletion() {
            }

            @Override
            public void afterCompletion(int status) {
                resumen.confirmada = status == Status.STATUS_COMMITTED;
            }
        };
    }

    /**
     * RFC vigentes (estado 'A') de una lista que vinieron en el último listado: sin los
     * publicados sin RFC ni los marcados como "no aparece", para compararlos contra los RFC
     * de un archivo nuevo.
     */
    public long contarActivos(TipoListaNegra tipo) {
        return em.createQuery("SELECT COUNT(r) FROM RnGcListaNegraTbl r WHERE r.idTipoLista.tipoLista = :tipoLista AND r.estado = 'A'"
                + " AND r.rfc IS NOT NULL AND TRIM(r.rfc) <> '' AND r.noApareceDesde IS NULL", Long.class)
                .setParameter("tipoLista", tipo.getEtiqueta()).getSingleResult();
    }

    // ------------------------------------------------------------ cruce con CFDI

    /*
     * CTR-12 (S14): los CFDI del usuario (creadoPor) cuya contraparte está en una lista. Entran
     * los timbrados (también los viejos con estatus NULL, que sí traen UUID) y los que están
     * "En proceso", para avisar antes de terminar; no entran los cancelados, los guardados sin
     * timbrar ni la nómina (la contraparte es el trabajador).
     */
    private static final String SELECT_CFDI = "SELECT c.id, c.creadoPor, c.uuid, c.fechaExpedicion, c.fechaCreacion,"
            + " c.rfcEmisor, c.nombreEmisor, c.rfcReceptor, c.nombreReceptor, c.estatus FROM RnGcCfdisTbl c WHERE ";
    private static final String FILTRO_CFDI = " AND (c.estatus IS NULL OR c.estatus IN ('Timbrado', 'En proceso'))"
            + " AND (c.tipoComprobante IS NULL OR c.tipoComprobante <> 'N')";

    /** Cruza contra las listas los CFDI que tienen como emisor o receptor alguno de estos RFC. */
    private int cruzarCfdiDeRfcs(Set<String> rfcs, Date ahora) {
        List<String> todos = new ArrayList<>(rfcs);
        int total = 0;
        for (int i = 0; i < todos.size(); i += LOTE) {
            List<String> lote = todos.subList(i, Math.min(i + LOTE, todos.size()));
            total += cruzarCfdi(em.createQuery(SELECT_CFDI + "(c.rfcEmisor IN :rfcs OR c.rfcReceptor IN :rfcs)" + FILTRO_CFDI, Object[].class)
                    .setParameter("rfcs", lote).getResultList(), ahora);
        }
        return total;
    }

    /**
     * Cruza contra las listas los CFDI creados o modificados desde esa fecha. Con la fecha 0
     * revisa todo el histórico. Regresa cuántos avisos generó.
     */
    public int cruzarCfdiDesde(Date desde) {
        Date ahora = new Date();
        int total = 0;
        for (int inicio = 0;; inicio += LOTE) {
            List<Object[]> filas = em.createQuery(SELECT_CFDI + "c.ultimaFechaActualizacion >= :desde" + FILTRO_CFDI + " ORDER BY c.id", Object[].class)
                    .setParameter("desde", desde).setFirstResult(inicio).setMaxResults(LOTE).getResultList();
            total += cruzarCfdi(filas, ahora);
            if (filas.size() < LOTE) {
                return total;
            }
        }
    }

    private int cruzarCfdi(List<Object[]> filas, Date ahora) {
        if (filas.isEmpty()) {
            return 0;
        }
        Set<Integer> usuarios = new HashSet<>();
        List<Integer> ids = new ArrayList<>();
        for (Object[] f : filas) {
            ids.add((Integer) f[0]);
            usuarios.add(((Number) f[1]).intValue());
        }
        Map<Integer, String> rfcUsuario = new HashMap<>();
        for (Object[] u : em.createQuery("SELECT u.id, u.rfc FROM RnGcUsuariosTbl u WHERE u.id IN :ids", Object[].class)
                .setParameter("ids", new ArrayList<>(usuarios)).getResultList()) {
            rfcUsuario.put((Integer) u[0], ListaNegraCsv.limpiarRfc((String) u[1]));
        }
        Map<String, List<RnGcListaNegraTbl>> listas = new HashMap<>();
        Set<String> contrapartes = new HashSet<>();
        for (Object[] f : filas) {
            String contraparte = contraparte(f, rfcUsuario);
            if (contraparte != null) {
                contrapartes.add(contraparte);
            }
        }
        if (contrapartes.isEmpty()) {
            return 0;
        }
        for (RnGcListaNegraTbl ln : em.createNamedQuery("RnGcListaNegraTbl.findActivosByRfcs", RnGcListaNegraTbl.class)
                .setParameter("rfcs", new ArrayList<>(contrapartes)).getResultList()) {
            if (SemaforoListaNegra.vigente(ln.getSituacionContribuyente())) {
                listas.computeIfAbsent(ListaNegraCsv.limpiarRfc(ln.getRfc()), k -> new ArrayList<>()).add(ln);
            }
        }
        if (listas.isEmpty()) {
            return 0;
        }
        Set<String> existentes = new HashSet<>();
        for (Object[] a : em.createNamedQuery("RnGcListaNegraAvisoTbl.findClavesCfdi", Object[].class)
                .setParameter("ids", ids).getResultList()) {
            existentes.add(claveCfdi((Integer) a[0], (Integer) a[1], (String) a[2], (String) a[3]));
        }
        Map<Integer, Integer> despachos = despachosDe(usuarios);
        int total = 0;
        for (Object[] f : filas) {
            String contraparte = contraparte(f, rfcUsuario);
            List<RnGcListaNegraTbl> enListas = contraparte == null ? null : listas.get(contraparte);
            if (enListas == null) {
                continue;
            }
            Integer idCfdi = (Integer) f[0];
            boolean emitido = !contraparte.equals(ListaNegraCsv.limpiarRfc((String) f[5]));
            Date fechaCfdi = f[3] != null ? (Date) f[3] : (Date) f[4];
            for (RnGcListaNegraTbl ln : enListas) {
                for (Integer destinatario : destinatarios(((Number) f[1]).intValue(), despachos)) {
                    String tipoLista = ln.getIdTipoLista().getTipoLista();
                    if (!existentes.add(claveCfdi(destinatario, idCfdi, tipoLista, ln.getSituacionContribuyente()))) {
                        continue;
                    }
                    Date entrada = ListaNegraCsv.fechaEntrada(ln);
                    RnGcListaNegraAvisoTbl aviso = new RnGcListaNegraAvisoTbl();
                    aviso.setIdUsuario(destinatario);
                    aviso.setRfc(contraparte);
                    aviso.setNombre((String) (emitido ? f[8] : f[6]));
                    aviso.setTipoLista(tipoLista);
                    aviso.setEstadoNuevo(ln.getSituacionContribuyente());
                    aviso.setFechaAviso(ahora);
                    aviso.setVisto("N");
                    aviso.setIdCfdi(idCfdi);
                    aviso.setUuid((String) f[2]);
                    aviso.setFechaCfdi(fechaCfdi);
                    aviso.setRolCfdi(emitido ? "Emitido" : "Recibido");
                    aviso.setEstatusCfdi(f[9] != null ? (String) f[9] : "Timbrado");
                    aviso.setMomento(entrada == null || fechaCfdi == null ? null : (fechaCfdi.before(entrada) ? "ANTES" : "DURANTE"));
                    em.persist(aviso);
                    total++;
                }
            }
        }
        return total;
    }

    /** Despacho de cada usuario que pertenece a uno (usuario -> despacho). */
    private Map<Integer, Integer> despachosDe(Collection<Integer> usuarios) {
        Map<Integer, Integer> salida = new HashMap<>();
        if (usuarios.isEmpty()) {
            return salida;
        }
        for (Object[] u : em.createQuery("SELECT u.id, u.despachoId.id FROM RnGcUsuariosTbl u"
                + " WHERE u.id IN :ids AND u.despachoId IS NOT NULL", Object[].class)
                .setParameter("ids", new ArrayList<>(usuarios)).getResultList()) {
            salida.put((Integer) u[0], (Integer) u[1]);
        }
        return salida;
    }

    /**
     * Quién recibe un aviso de este usuario: él y, si pertenece a un despacho, también el
     * despacho, con su propio renglón para que cada uno lo marque como visto por su lado.
     */
    private static List<Integer> destinatarios(int idUsuario, Map<Integer, Integer> despachos) {
        Integer despacho = despachos.get(idUsuario);
        return despacho == null || despacho == idUsuario
                ? Collections.singletonList(idUsuario) : Arrays.asList(idUsuario, despacho);
    }

    /**
     * RFC de la otra parte del CFDI; null si el usuario no es ni emisor ni receptor, o si la otra
     * parte es un RFC genérico (público en general o extranjero).
     */
    static String contraparte(Object[] f, Map<Integer, String> rfcUsuario) {
        String propio = rfcUsuario.get(((Number) f[1]).intValue());
        String emisor = ListaNegraCsv.limpiarRfc((String) f[5]);
        String receptor = ListaNegraCsv.limpiarRfc((String) f[7]);
        if (propio == null || propio.isEmpty()) {
            return null;
        }
        String otra = null;
        if (propio.equals(emisor)) {
            otra = receptor;
        } else if (propio.equals(receptor)) {
            otra = emisor;
        }
        return otra == null || otra.isEmpty() || ListaNegraCsv.esRfcGenerico(otra) ? null : otra;
    }

    private static String claveCfdi(Integer idUsuario, Integer idCfdi, String tipoLista, String estado) {
        return idUsuario + "|" + idCfdi + "|" + tipoLista + "|" + normal(estado);
    }

    // ------------------------------------------------------------ bitácora de revisiones

    /** Revisiones del DOF desde esa fecha, por día (aaaa-MM-dd). */
    public Map<String, RnGcListaNegraRevisionTbl> revisionesDof(Date desde) {
        Map<String, RnGcListaNegraRevisionTbl> porDia = new HashMap<>();
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd");
        for (RnGcListaNegraRevisionTbl r : em.createNamedQuery("RnGcListaNegraRevisionTbl.findByFuenteDesde", RnGcListaNegraRevisionTbl.class)
                .setParameter("fuente", RnGcListaNegraRevisionTbl.FUENTE_DOF).setParameter("desde", desde).getResultList()) {
            porDia.put(f.format(r.getFecha()), r);
        }
        return porDia;
    }

    /** La revisión de una fuente sin fecha (CSV o CFDI), o null si nunca se ha hecho. */
    public RnGcListaNegraRevisionTbl revision(String fuente) {
        List<RnGcListaNegraRevisionTbl> l = em.createNamedQuery("RnGcListaNegraRevisionTbl.findByFuenteSinFecha", RnGcListaNegraRevisionTbl.class)
                .setParameter("fuente", fuente).setMaxResults(1).getResultList();
        return l.isEmpty() ? null : l.get(0);
    }

    /**
     * Guarda el resultado de una revisión. Un ERROR suma un intento; un OK los reinicia. Con
     * marca null se conserva la anterior (p. ej. el ETag del último CSV que sí se cargó).
     * Devuelve la revisión guardada, con sus intentos.
     */
    public RnGcListaNegraRevisionTbl registrarRevision(String fuente, Date fecha, String estado, String marca, String mensaje) {
        List<RnGcListaNegraRevisionTbl> l = fecha == null
                ? em.createNamedQuery("RnGcListaNegraRevisionTbl.findByFuenteSinFecha", RnGcListaNegraRevisionTbl.class)
                        .setParameter("fuente", fuente).setMaxResults(1).getResultList()
                : em.createNamedQuery("RnGcListaNegraRevisionTbl.findByFuenteFecha", RnGcListaNegraRevisionTbl.class)
                        .setParameter("fuente", fuente).setParameter("fecha", fecha).setMaxResults(1).getResultList();
        RnGcListaNegraRevisionTbl r = l.isEmpty() ? new RnGcListaNegraRevisionTbl() : l.get(0);
        r.setFuente(fuente);
        r.setFecha(fecha);
        r.setEstado(estado);
        r.setIntentos(RnGcListaNegraRevisionTbl.ERROR.equals(estado) ? r.getIntentos() + 1 : 0);
        if (marca != null) {
            r.setMarca(marca);
        }
        r.setMensaje(mensaje != null && mensaje.length() > 4000 ? mensaje.substring(0, 4000) + "…" : mensaje);
        r.setFechaRevision(new Date());
        if (r.getId() == null) {
            em.persist(r);
        }
        return r;
    }

    /** Revisiones que ya fallaron esa cantidad de veces seguidas (para el aviso al administrador). */
    public List<RnGcListaNegraRevisionTbl> revisionesAgotadas(int intentos) {
        return em.createQuery("SELECT r FROM RnGcListaNegraRevisionTbl r WHERE r.estado = :error AND r.intentos >= :intentos"
                + " ORDER BY r.fechaRevision DESC", RnGcListaNegraRevisionTbl.class)
                .setParameter("error", RnGcListaNegraRevisionTbl.ERROR).setParameter("intentos", intentos).getResultList();
    }

    /** Las últimas revisiones, para la pantalla del administrador. */
    public List<RnGcListaNegraRevisionTbl> revisionesRecientes(int maximo) {
        return em.createNamedQuery("RnGcListaNegraRevisionTbl.findRecientes", RnGcListaNegraRevisionTbl.class)
                .setMaxResults(maximo).getResultList();
    }

    private static String normal(String situacion) {
        return situacion == null ? null : situacion.trim().toLowerCase();
    }

    private void insertar(RnGcListaNegraTbl fila, RnGcTipoListaNegraTbl cabecera, int idUsuario, Date ahora) {
        fila.setIdTipoLista(cabecera);
        fila.setCreadoPor(idUsuario);
        fila.setFechaCreacion(ahora);
        fila.setUltimaActualizacionPor(idUsuario);
        fila.setUltimaFechaActualizacion(ahora);
        fila.setEstado("A");
        em.persist(fila);
    }

    /** Qué se hace con un RFC del archivo que ya estaba guardado en la lista. */
    enum Accion {
        /** No se toca. */
        SIN_CAMBIOS,
        /** Solo se reparan caracteres dañados; se queda en su publicación y no avisa. */
        CORREGIR,
        /** Cambió algún dato o vuelve a aparecer después de faltar: se reescribe. */
        ACTUALIZAR
    }

    /**
     * Decide qué hacer con una fila del archivo cuyo RFC ya estaba guardado (ver
     * {@link #comparar}, que también corrige la fila). Si el registro estaba marcado como "no
     * aparece", quitarle la marca es un cambio aunque los datos vengan iguales; también lo es que
     * cambien sus episodios abiertos (CTR-12.2).
     */
    static Accion accion(RnGcListaNegraTbl fila, RnGcListaNegraTbl actual) {
        Comparacion c = comparar(fila, actual);
        if (actual.getNoApareceDesde() != null || c == Comparacion.DISTINTO
                || !texto(fila.getEpisodiosAbiertos()).equals(texto(actual.getEpisodiosAbiertos()))) {
            return Accion.ACTUALIZAR;
        }
        return c == Comparacion.IGUAL ? Accion.SIN_CAMBIOS : Accion.CORREGIR;
    }

    /**
     * Marca un RFC que no vino en un listado completo del SAT. Regresa true solo la primera
     * vez; si ya estaba marcado no cambia nada (ni se vuelve a avisar).
     */
    static boolean marcarNoAparece(RnGcListaNegraTbl ln, Date ahora) {
        if (ln.getNoApareceDesde() != null) {
            return false;
        }
        ln.setNoApareceDesde(ahora);
        return true;
    }

    /** Cómo quedan los publicados sin RFC después de comparar el archivo con lo guardado. */
    static final class ReemplazoSinRfc {

        /** Del archivo y sin igual guardado: se insertan. */
        final List<RnGcListaNegraTbl> nuevos = new ArrayList<>();
        /** Guardados que ya no vienen en el archivo: se inactivan. */
        final List<RnGcListaNegraTbl> sobran = new ArrayList<>();
        /** Del archivo que ya estaban guardados: no se tocan. */
        int iguales;
    }

    /**
     * Empareja los publicados sin RFC del archivo con los guardados de la misma lista por
     * nombre y situación (sin espacios de más ni distinguir mayúsculas). Primero busca el
     * texto exacto y luego uno que solo difiera en caracteres dañados ({@link #DANADO}). Cada
     * guardado empata con una sola fila, así no se duplican.
     */
    static ReemplazoSinRfc reemplazarSinRfc(List<RnGcListaNegraTbl> deArchivo, List<RnGcListaNegraTbl> guardados) {
        ReemplazoSinRfc r = new ReemplazoSinRfc();
        List<RnGcListaNegraTbl> libres = new ArrayList<>(guardados);
        List<RnGcListaNegraTbl> sinPareja = new ArrayList<>();
        for (RnGcListaNegraTbl fila : deArchivo) {
            if (tomarPareja(fila, libres, false)) {
                r.iguales++;
            } else {
                sinPareja.add(fila);
            }
        }
        for (RnGcListaNegraTbl fila : sinPareja) {
            if (tomarPareja(fila, libres, true)) {
                r.iguales++;
            } else {
                r.nuevos.add(fila);
            }
        }
        r.sobran.addAll(libres);
        return r;
    }

    private static boolean tomarPareja(RnGcListaNegraTbl fila, List<RnGcListaNegraTbl> libres, boolean tolerante) {
        String clave = claveSinRfc(fila);
        for (Iterator<RnGcListaNegraTbl> it = libres.iterator(); it.hasNext();) {
            String otra = claveSinRfc(it.next());
            if (clave.equals(otra) || (tolerante && compatibles(clave, otra))) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    /** Nombre y situación sin espacios de más y en mayúsculas. */
    static String claveSinRfc(RnGcListaNegraTbl ln) {
        return sinEspacios(ln.getNombreContribuyente()) + "|" + sinEspacios(ln.getSituacionContribuyente());
    }

    private static String sinEspacios(String x) {
        return x == null ? "" : x.replaceAll("\\s+", " ").trim().toUpperCase(Locale.ROOT);
    }

    private void inactivar(RnGcListaNegraTbl ln, int idUsuario, Date ahora) {
        ln.setEstado("I");
        ln.setUltimaActualizacionPor(idUsuario);
        ln.setUltimaFechaActualizacion(ahora);
    }

    /** Carácter que queda en lugar de los bytes que no se pudieron leer (p. ej. una Ñ mal guardada). */
    static final char DANADO = '�';

    /** Un campo de la lista; se lee y se escribe igual al comparar y al copiar. */
    private static final class Campo {

        final Function<RnGcListaNegraTbl, String> leer;
        final BiConsumer<RnGcListaNegraTbl, String> escribir;

        Campo(Function<RnGcListaNegraTbl, String> leer, BiConsumer<RnGcListaNegraTbl, String> escribir) {
            this.leer = leer;
            this.escribir = escribir;
        }
    }

    /** Los campos que la carga compara y copia; una columna nueva se agrega aquí. */
    private static final List<Campo> CAMPOS = Arrays.asList(
            new Campo(RnGcListaNegraTbl::getRfc, RnGcListaNegraTbl::setRfc),
            new Campo(RnGcListaNegraTbl::getNombreContribuyente, RnGcListaNegraTbl::setNombreContribuyente),
            new Campo(RnGcListaNegraTbl::getSituacionContribuyente, RnGcListaNegraTbl::setSituacionContribuyente),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalPresuncionSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalPresuncionSAT),
            new Campo(RnGcListaNegraTbl::getPublicacionSATpresuntos, RnGcListaNegraTbl::setPublicacionSATpresuntos),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalPresuncionDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalPresuncionDOF),
            new Campo(RnGcListaNegraTbl::getPublicacionDOFpresuntos, RnGcListaNegraTbl::setPublicacionDOFpresuntos),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDesvirtuadoSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDesvirtuadoSAT),
            new Campo(RnGcListaNegraTbl::getPublicacionSATdesvirtuados, RnGcListaNegraTbl::setPublicacionSATdesvirtuados),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDesvirtuadoDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDesvirtuadoDOF),
            new Campo(RnGcListaNegraTbl::getPublicacionDOFdesvirtuados, RnGcListaNegraTbl::setPublicacionDOFdesvirtuados),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDefinitivoSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDefinitivoSAT),
            new Campo(RnGcListaNegraTbl::getPublicacionSATdefinitivos, RnGcListaNegraTbl::setPublicacionSATdefinitivos),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDefinitivoDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDefinitivoDOF),
            new Campo(RnGcListaNegraTbl::getPublicacionDOFdefinitivos, RnGcListaNegraTbl::setPublicacionDOFdefinitivos),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalSentenciaSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalSentenciaSAT),
            new Campo(RnGcListaNegraTbl::getPublicacionSATsentencia, RnGcListaNegraTbl::setPublicacionSATsentencia),
            new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalSentenciaDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalSentenciaDOF),
            new Campo(RnGcListaNegraTbl::getPublicacionDOFsentencia, RnGcListaNegraTbl::setPublicacionDOFsentencia),
            new Campo(RnGcListaNegraTbl::getOficioResolucion, RnGcListaNegraTbl::setOficioResolucion),
            new Campo(RnGcListaNegraTbl::getNotificacionBuzon, RnGcListaNegraTbl::setNotificacionBuzon),
            new Campo(RnGcListaNegraTbl::getNotificacionEstrados, RnGcListaNegraTbl::setNotificacionEstrados));

    /** Cómo se compara una fila del archivo con el registro guardado. */
    enum Comparacion {
        /** Mismos datos, también si el archivo solo trae caracteres dañados. */
        IGUAL,
        /** Solo completa caracteres que estaban guardados dañados ({@link #DANADO}). */
        SOLO_REPARA,
        /** Algún dato cambió de verdad. */
        DISTINTO
    }

    /**
     * Compara una fila del archivo con el registro guardado. Si el archivo trae un carácter
     * dañado se conserva el guardado (se corrige la fila), así una Ñ o un acento mal guardado
     * nunca cuenta como cambio; si el dañado es el guardado y el archivo lo trae legible, es
     * una corrección, no un cambio. Un campo que el archivo trae vacío y que ya teníamos lleno
     * se conserva y no cuenta como cambio.
     */
    static Comparacion comparar(RnGcListaNegraTbl fila, RnGcListaNegraTbl actual) {
        boolean igual = true;
        for (Campo c : CAMPOS) {
            String deArchivo = texto(c.leer.apply(fila));
            String guardado = texto(c.leer.apply(actual));
            if (deArchivo.isEmpty() && !guardado.isEmpty()) {
                // El CSV nunca borra un dato que ya tenemos (p. ej. la publicación en el DOF que
                // se llenó desde el DOF antes de que el SAT actualizara el archivo).
                c.escribir.accept(fila, c.leer.apply(actual));
                continue;
            }
            if (deArchivo.indexOf(DANADO) >= 0 && compatibles(deArchivo, guardado)) {
                c.escribir.accept(fila, c.leer.apply(actual));
                deArchivo = guardado;
            }
            if (!deArchivo.equals(guardado)) {
                if (!compatibles(deArchivo, guardado)) {
                    return Comparacion.DISTINTO;
                }
                igual = false;
            }
        }
        return igual ? Comparacion.IGUAL : Comparacion.SOLO_REPARA;
    }

    /** true si la fila del archivo trae los mismos datos que el registro guardado (ver {@link #comparar}). */
    static boolean mismosDatos(RnGcListaNegraTbl de, RnGcListaNegraTbl a) {
        return comparar(de, a) == Comparacion.IGUAL;
    }

    /** Texto sin espacios en los extremos; null cuenta como vacío. */
    private static String texto(String x) {
        return x == null ? "" : x.trim();
    }

    /** Mismo largo y cada carácter igual o dañado en alguno de los dos lados. */
    private static boolean compatibles(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        for (int i = 0; i < a.length(); i++) {
            char x = a.charAt(i);
            char y = b.charAt(i);
            if (x != y && x != DANADO && y != DANADO) {
                return false;
            }
        }
        return true;
    }

    /**
     * Copia los datos de la fila del archivo al registro guardado. Los episodios abiertos
     * (CTR-12.2) van aparte de {@link #CAMPOS}: si el archivo ya no los trae se borran, porque
     * el episodio se resolvió.
     */
    static void copiarDatos(RnGcListaNegraTbl de, RnGcListaNegraTbl a) {
        for (Campo c : CAMPOS) {
            c.escribir.accept(a, c.leer.apply(de));
        }
        a.setEpisodiosAbiertos(de.getEpisodiosAbiertos());
    }

    /**
     * Un aviso por usuario y RFC cuyo cliente o proveedor entró, cambió o salió de la lista;
     * si el usuario pertenece a un despacho, el despacho recibe también el suyo.
     */
    private int generarAvisos(TipoListaNegra tipo, List<Cambio> cambios, Date ahora) {
        if (cambios.isEmpty()) {
            return 0;
        }
        Map<String, Cambio> porRfc = new LinkedHashMap<>();
        for (Cambio c : cambios) {
            porRfc.put(c.rfc, c);
        }
        List<String> rfcs = new ArrayList<>(porRfc.keySet());
        Set<String> generados = new HashSet<>();
        int total = 0;
        for (int i = 0; i < rfcs.size(); i += LOTE) {
            List<String> lote = rfcs.subList(i, Math.min(i + LOTE, rfcs.size()));
            List<RnGcPersonasTbl> personas = personasPorRfc(lote);
            Set<Integer> duenos = new HashSet<>();
            for (RnGcPersonasTbl p : personas) {
                duenos.add(p.getCreadoPor());
            }
            Map<Integer, Integer> despachos = despachosDe(duenos);
            for (RnGcPersonasTbl p : personas) {
                String rfc = ListaNegraCsv.limpiarRfc(p.getRfc());
                Cambio c = porRfc.get(rfc);
                if (c == null) {
                    continue;
                }
                for (Integer destinatario : destinatarios(p.getCreadoPor(), despachos)) {
                    if (!generados.add(destinatario + "|" + rfc)) {
                        continue;
                    }
                    RnGcListaNegraAvisoTbl aviso = new RnGcListaNegraAvisoTbl();
                    aviso.setIdUsuario(destinatario);
                    aviso.setIdPersona(p.getId());
                    aviso.setRfc(rfc);
                    aviso.setNombre(p.getNombre());
                    aviso.setTipoLista(tipo.getEtiqueta());
                    aviso.setEstadoAnterior(c.anterior);
                    aviso.setEstadoNuevo(c.nuevo);
                    aviso.setFechaAviso(ahora);
                    aviso.setVisto("N");
                    em.persist(aviso);
                    total++;
                }
            }
        }
        return total;
    }

    private List<RnGcPersonasTbl> personasPorRfc(List<String> rfcs) {
        if (rfcs.isEmpty()) {
            return Collections.emptyList();
        }
        return em.createQuery("SELECT p FROM RnGcPersonasTbl p WHERE UPPER(TRIM(p.rfc)) IN :rfcs", RnGcPersonasTbl.class)
                .setParameter("rfcs", rfcs).getResultList();
    }

    // ------------------------------------------------------------- 49 Bis X

    /**
     * Revisa las dos ediciones (MAT, VES) de una fecha del DOF y carga cada oficio de
     * 49 Bis fracción X que encuentre. Todo o nada por oficio: un oficio sin la tabla del
     * anexo o con un renglón sin RFC válido no se carga y se informa.
     */
    public Resumen49BisX importar49BisX(Date fecha, int idUsuario) {
        Resumen49BisX r = new Resumen49BisX();
        Calendar cal = Calendar.getInstance();
        cal.setTime(fecha);
        String fechaTexto = new SimpleDateFormat("dd/MM/yyyy").format(fecha);
        for (String edicion : DofParser.EDICIONES) {
            String indice;
            try {
                indice = DofHttp.get(DofParser.urlIndice(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1,
                        cal.get(Calendar.DAY_OF_MONTH), edicion));
            } catch (IOException ex) {
                r.errores.add("No se pudo consultar el DOF " + fechaTexto + " edición " + EnlaceDof.nombreEdicion(edicion)
                        + ": " + ex.getMessage());
                continue;
            }
            for (DofParser.NotaDof nota : DofParser.notasDelIndice(indice)) {
                if (DofParser.es49BisX(nota.getTitulo())) {
                    cargarNota49BisX(nota, edicion, fecha, idUsuario, r);
                } else if (DofParser.es69B(nota.getTitulo())) {
                    completarDof(nota, edicion, fecha, idUsuario, r);
                }
            }
        }
        return r;
    }

    /** Etapas del 69-B / 69-B Bis: oficio SAT, oficio DOF y fecha DOF. */
    private static final List<List<Campo>> ETAPAS_DOF = Arrays.asList(
            Arrays.asList(new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalPresuncionSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalPresuncionSAT),
                    new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalPresuncionDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalPresuncionDOF),
                    new Campo(RnGcListaNegraTbl::getPublicacionDOFpresuntos, RnGcListaNegraTbl::setPublicacionDOFpresuntos)),
            Arrays.asList(new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDesvirtuadoSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDesvirtuadoSAT),
                    new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDesvirtuadoDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDesvirtuadoDOF),
                    new Campo(RnGcListaNegraTbl::getPublicacionDOFdesvirtuados, RnGcListaNegraTbl::setPublicacionDOFdesvirtuados)),
            Arrays.asList(new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDefinitivoSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDefinitivoSAT),
                    new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalDefinitivoDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalDefinitivoDOF),
                    new Campo(RnGcListaNegraTbl::getPublicacionDOFdefinitivos, RnGcListaNegraTbl::setPublicacionDOFdefinitivos)),
            Arrays.asList(new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalSentenciaSAT, RnGcListaNegraTbl::setNumeroFechaOficioGlobalSentenciaSAT),
                    new Campo(RnGcListaNegraTbl::getNumeroFechaOficioGlobalSentenciaDOF, RnGcListaNegraTbl::setNumeroFechaOficioGlobalSentenciaDOF),
                    new Campo(RnGcListaNegraTbl::getPublicacionDOFsentencia, RnGcListaNegraTbl::setPublicacionDOFsentencia)));

    /**
     * CTR-12: un oficio del 69-B o 69-B Bis publicado en el DOF completa los registros vigentes
     * que ya traen ese oficio del SAT pero todavía no la publicación en el DOF (el CSV del SAT
     * la agrega días o semanas después). No genera avisos: la situación no cambia.
     */
    private void completarDof(DofParser.NotaDof nota, String edicion, Date fecha, int idUsuario, Resumen49BisX r) {
        String digitos = DofParser.digitosOficio(nota.getTitulo());
        if (digitos.isEmpty()) {
            return;
        }
        guardarNota(digitos, fecha, edicion, nota.getCodigo(), nota.getTitulo());
        Date ahora = new Date();
        int completados = 0;
        if (r.vigentes69B == null) { // una sola lectura por día revisado
            r.vigentes69B = new ArrayList<>();
            for (TipoListaNegra tipo : new TipoListaNegra[]{TipoListaNegra.LISTA_69B, TipoListaNegra.LISTA_69B_BIS}) {
                r.vigentes69B.addAll(em.createNamedQuery("RnGcListaNegraTbl.findActivosByTipoLista", RnGcListaNegraTbl.class)
                        .setParameter("tipoLista", tipo.getEtiqueta()).getResultList());
            }
        }
        for (RnGcListaNegraTbl ln : r.vigentes69B) {
            if (completarDof(ln, digitos, nota.getFecha())) {
                ln.setUltimaActualizacionPor(idUsuario);
                ln.setUltimaFechaActualizacion(ahora);
                completados++;
            }
        }
        if (completados > 0) {
            r.cargados.add("Oficio " + DofParser.numeroOficio(nota.getTitulo()) + " (69-B, " + EnlaceDof.nombreEdicion(edicion)
                    + "): publicación en el DOF completada en " + completados + (completados == 1 ? " registro." : " registros."));
        }
    }

    /**
     * Llena oficio y fecha del DOF de la etapa cuyo oficio SAT es {@code digitos}, solo si la
     * fecha del DOF está vacía. Regresa true si cambió algo.
     */
    static boolean completarDof(RnGcListaNegraTbl ln, String digitos, String fechaDdMmAaaa) {
        boolean cambio = false;
        for (List<Campo> etapa : ETAPAS_DOF) {
            String sat = etapa.get(0).leer.apply(ln);
            if (texto(etapa.get(2).leer.apply(ln)).isEmpty() && digitos.equals(DofParser.digitosOficio(sat))) {
                if (texto(etapa.get(1).leer.apply(ln)).isEmpty()) {
                    etapa.get(1).escribir.accept(ln, sat);
                }
                etapa.get(2).escribir.accept(ln, fechaDdMmAaaa);
                cambio = true;
            }
        }
        return cambio;
    }

    private void cargarNota49BisX(DofParser.NotaDof nota, String edicion, Date fecha, int idUsuario, Resumen49BisX r) {
        String oficio = DofParser.numeroOficio(nota.getTitulo());
        List<RnGcTipoListaNegraTbl> previos = em.createNamedQuery("RnGcTipoListaNegraTbl.findByFolioPublicacionCreadoPor", RnGcTipoListaNegraTbl.class)
                .setParameter("folioPublicacion", oficio).getResultList();
        if (!previos.isEmpty()) {
            r.omitidos.add("Oficio " + oficio + ": ya estaba cargado.");
            return;
        }
        String html;
        try {
            html = DofHttp.get(DofParser.urlNota(nota.getCodigo(), nota.getFecha()));
        } catch (IOException ex) {
            r.errores.add("Oficio " + oficio + ": no se pudo abrir la nota del DOF (" + ex.getMessage() + ").");
            return;
        }
        List<String[]> anexo = DofParser.anexo49BisX(html);
        if (anexo == null || anexo.isEmpty()) {
            r.errores.add("Oficio " + oficio + ": la nota no trae la tabla del Anexo 1; no se cargó.");
            return;
        }
        String fechaOficio = DofParser.fechaOficio(html);
        List<RnGcListaNegraTbl> filas = new ArrayList<>();
        for (int i = 0; i < anexo.size(); i++) {
            String[] c = anexo.get(i);
            String rfc = c.length > 0 ? ListaNegraCsv.limpiarRfc(c[0]) : "";
            if (c.length != 7 || !ListaNegraCsv.RFC_VALIDO.matcher(rfc).matches()) {
                r.errores.add("Oficio " + oficio + ": el renglón " + (i + 1) + " del anexo no trae un RFC válido; no se cargó el oficio.");
                return;
            }
            RnGcListaNegraTbl ln = new RnGcListaNegraTbl();
            ln.setRfc(rfc);
            ln.setNombreContribuyente(c[1]);
            ln.setSituacionContribuyente("Definitivo");
            ln.setNumeroFechaOficioGlobalDefinitivoDOF(oficio + (fechaOficio != null ? " de fecha " + fechaOficio : ""));
            ln.setPublicacionDOFdefinitivos(nota.getFecha());
            ln.setOficioResolucion(DofParser.numeroOficio(c[2]) + resto(c[2]));
            ln.setNotificacionBuzon(rango(c[3], c[4]));
            ln.setNotificacionEstrados(rango(c[5], c[6]));
            filas.add(ln);
        }
        Resumen res = importar(TipoListaNegra.LISTA_49BIS_X, filas, idUsuario, oficio, fecha, false);
        guardarNota(DofParser.digitosOficio(nota.getTitulo()), fecha, edicion, nota.getCodigo(), nota.getTitulo());
        r.cargados.add("Oficio " + oficio + " (" + EnlaceDof.nombreEdicion(edicion) + "): " + filas.size()
                + (filas.size() == 1 ? " contribuyente." : " contribuyentes."));
        r.registros += filas.size();
        r.avisos += res.getAvisos();
    }

    /** La parte " del 15 de junio de 2026" de "500-05-...-2026- 16368 del 15 de junio de 2026". */
    private static String resto(String texto) {
        int i = texto.indexOf(" del ");
        return i >= 0 ? texto.substring(i) : "";
    }

    private static String rango(String notificacion, String surteEfectos) {
        boolean hayN = notificacion != null && !notificacion.isEmpty();
        boolean hayS = surteEfectos != null && !surteEfectos.isEmpty();
        if (!hayN && !hayS) {
            return null;
        }
        return (hayN ? notificacion : "-") + " / " + (hayS ? surteEfectos : "-");
    }

    // ------------------------------------------------------------ consultas

    /**
     * Registros activos de todas las listas para un RFC, con semáforo y ligas al DOF. Un RFC
     * genérico (público en general o extranjero) no trae nada.
     */
    public List<CoincidenciaListaNegra> coincidencias(String rfc) {
        List<CoincidenciaListaNegra> salida = new ArrayList<>();
        String limpio = ListaNegraCsv.limpiarRfc(rfc);
        if (limpio.isEmpty() || ListaNegraCsv.esRfcGenerico(limpio)) {
            return salida;
        }
        for (RnGcListaNegraTbl ln : em.createNamedQuery("RnGcListaNegraTbl.findByRfc", RnGcListaNegraTbl.class)
                .setParameter("rfc", limpio).getResultList()) {
            salida.add(armar(ln));
        }
        return salida;
    }

    /**
     * Clientes y proveedores que están en alguna lista, de los usuarios del alcance: el propio
     * usuario o, si es despacho, el despacho y sus contribuyentes.
     */
    public List<CoincidenciaListaNegra> coincidenciasDeUsuarios(List<Integer> idsUsuario) {
        List<RnGcPersonasTbl> personas = em.createQuery("SELECT p FROM RnGcPersonasTbl p WHERE p.creadoPor IN :ids", RnGcPersonasTbl.class)
                .setParameter("ids", idsUsuario).getResultList();
        Map<String, List<RnGcPersonasTbl>> porRfc = new LinkedHashMap<>();
        for (RnGcPersonasTbl p : personas) {
            String rfc = ListaNegraCsv.limpiarRfc(p.getRfc());
            if (!rfc.isEmpty() && !ListaNegraCsv.esRfcGenerico(rfc)) {
                porRfc.computeIfAbsent(rfc, k -> new ArrayList<>()).add(p);
            }
        }
        List<CoincidenciaListaNegra> salida = new ArrayList<>();
        List<String> rfcs = new ArrayList<>(porRfc.keySet());
        for (int i = 0; i < rfcs.size(); i += LOTE) {
            List<String> lote = rfcs.subList(i, Math.min(i + LOTE, rfcs.size()));
            for (RnGcListaNegraTbl ln : em.createNamedQuery("RnGcListaNegraTbl.findActivosByRfcs", RnGcListaNegraTbl.class)
                    .setParameter("rfcs", lote).getResultList()) {
                for (RnGcPersonasTbl p : porRfc.getOrDefault(ln.getRfc(), Collections.<RnGcPersonasTbl>emptyList())) {
                    salida.add(armar(ln).conPersona(p.getId(), p.getTipoPersona(), p.getNombre()));
                }
            }
        }
        return salida;
    }

    /** Leyenda de la búsqueda manual para los registros que el SAT publica sin RFC. */
    public static final String SIN_RFC_PUBLICADO = "Sin RFC publicado por el SAT";

    /**
     * CTR-12 (A4): registros activos de todas las listas cuyo nombre contiene el texto, con
     * semáforo y ligas al DOF; incluye los publicados sin RFC. Misma búsqueda que
     * {@link RnGcListaNegraTblFacade#obtenerXNombre(String)}.
     */
    public List<CoincidenciaListaNegra> coincidenciasPorNombre(String nombre) {
        List<CoincidenciaListaNegra> salida = new ArrayList<>();
        String patron = RnGcListaNegraTblFacade.patronNombre(nombre);
        if (patron == null) {
            return salida;
        }
        for (RnGcListaNegraTbl ln : em.createQuery("SELECT r FROM RnGcListaNegraTbl r WHERE UPPER(r.nombreContribuyente) LIKE :patron ESCAPE '!'"
                + " AND r.estado = 'A' ORDER BY r.nombreContribuyente", RnGcListaNegraTbl.class)
                .setParameter("patron", patron).getResultList()) {
            salida.add(armar(ln));
        }
        return salida;
    }

    /**
     * CTR-12 (A4): en la búsqueda manual la columna del nombre muestra al contribuyente de la
     * lista y, debajo, la leyenda si el SAT no publicó su RFC.
     */
    public static CoincidenciaListaNegra paraBusquedaManual(CoincidenciaListaNegra c) {
        String rfc = c.getRfc();
        return c.conPersona(null, rfc == null || rfc.trim().isEmpty() ? SIN_RFC_PUBLICADO : null, c.getNombreContribuyente());
    }

    /**
     * CTR-12 (B1): {avisos sin ver, CFDI "En proceso" cuya contraparte está vigente en una lista}
     * para la alerta al iniciar sesión. Un CFDI con avisos en varias listas cuenta una vez.
     */
    public int[] alertaInicio(int idUsuario) {
        return contarAlertaInicio(avisosNoVistos(idUsuario));
    }

    static int[] contarAlertaInicio(List<RnGcListaNegraAvisoTbl> avisos) {
        if (avisos == null) {
            return new int[]{0, 0};
        }
        Set<Integer> cfdis = new HashSet<>();
        for (RnGcListaNegraAvisoTbl a : avisos) {
            if (a.getIdCfdi() != null && "En proceso".equals(a.getEstatusCfdi())
                    && SemaforoListaNegra.vigente(a.getEstadoNuevo())) {
                cfdis.add(a.getIdCfdi());
            }
        }
        return new int[]{avisos.size(), cfdis.size()};
    }

    public List<RnGcListaNegraAvisoTbl> avisosNoVistos(int idUsuario) {
        return em.createNamedQuery("RnGcListaNegraAvisoTbl.findNoVistosByUsuario", RnGcListaNegraAvisoTbl.class)
                .setParameter("idUsuario", idUsuario).getResultList();
    }

    public int marcarAvisosVistos(int idUsuario) {
        return em.createNamedQuery("RnGcListaNegraAvisoTbl.marcarVistosByUsuario")
                .setParameter("idUsuario", idUsuario).executeUpdate();
    }

    private CoincidenciaListaNegra armar(RnGcListaNegraTbl ln) {
        EnlaceDof entrada = enlace("Presunción", ln.getNumeroFechaOficioGlobalPresuncionDOF(), ln.getPublicacionDOFpresuntos());
        if (entrada == null) {
            entrada = enlace("Definitivo", ln.getNumeroFechaOficioGlobalDefinitivoDOF(), ln.getPublicacionDOFdefinitivos());
        }
        EnlaceDof salida = enlace("Desvirtuado", ln.getNumeroFechaOficioGlobalDesvirtuadoDOF(), ln.getPublicacionDOFdesvirtuados());
        if (salida == null) {
            salida = enlace("Sentencia favorable", ln.getNumeroFechaOficioGlobalSentenciaDOF(), ln.getPublicacionDOFsentencia());
        }
        return new CoincidenciaListaNegra(ln, entrada, salida).conAbiertos(abiertos(ln));
    }

    /** CTR-12.2: los episodios abiertos del registro, cada uno con su liga al DOF. */
    public List<CoincidenciaListaNegra.Abierto> abiertos(RnGcListaNegraTbl ln) {
        List<CoincidenciaListaNegra.Abierto> abiertos = new ArrayList<>();
        for (EpisodioAbierto e : EpisodioAbierto.deTexto(ln == null ? null : ln.getEpisodiosAbiertos())) {
            abiertos.add(new CoincidenciaListaNegra.Abierto(e, enlace(e.getEtapa(), e.getOficioDof(), e.getFechaDof())));
        }
        return abiertos;
    }

    // ------------------------------------------------------------ ligas al DOF

    /**
     * Referencia al DOF de una etapa. La nota se busca en el índice del DOF de esa fecha
     * (MAT y luego VES) y se guarda en caché; si no se encuentra, la referencia queda como
     * el índice de ese día con fecha, edición (si se conoce) y oficio.
     */
    public EnlaceDof enlace(String etapa, String oficioCampo, String fechaDof) {
        Date fecha = parsear(fechaDof);
        String digitos = DofParser.digitosOficio(oficioCampo);
        if (fecha == null || digitos.isEmpty()) {
            return null;
        }
        String oficio = DofParser.numeroOficio(oficioCampo);
        String fechaTexto = fechaDof.trim();
        RnGcListaNegraDofTbl nota = buscarNota(digitos, fecha);
        if (nota == null && consultarDia(fecha)) {
            nota = buscarNota(digitos, fecha);
            if (nota == null) {
                guardar(digitos, fecha, null, null, null, RnGcListaNegraDofTbl.NO_ENCONTRADO);
            }
        }
        if (nota != null && RnGcListaNegraDofTbl.RESUELTO.equals(nota.getResuelto())) {
            return new EnlaceDof(etapa, oficio, fechaTexto, nota.getEdicion(),
                    DofParser.urlNota(nota.getCodigoNota(), fechaTexto), true);
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(fecha);
        return new EnlaceDof(etapa, oficio, fechaTexto, null, DofParser.urlIndice(cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), "MAT"), false);
    }

    private RnGcListaNegraDofTbl buscarNota(String digitos, Date fecha) {
        List<RnGcListaNegraDofTbl> r = em.createNamedQuery("RnGcListaNegraDofTbl.findByOficioFecha", RnGcListaNegraDofTbl.class)
                .setParameter("oficio", digitos).setParameter("fechaPublicacion", fecha).getResultList();
        return r.isEmpty() ? null : r.get(0);
    }

    /**
     * Lee las dos ediciones de una fecha y guarda en caché cada nota "Oficio ..." que traen.
     * Regresa false si alguna edición no se pudo leer (entonces nada se marca como no encontrado).
     */
    private boolean consultarDia(Date fecha) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(fecha);
        Set<String> conocidos = new HashSet<>();
        for (RnGcListaNegraDofTbl n : em.createNamedQuery("RnGcListaNegraDofTbl.findByFecha", RnGcListaNegraDofTbl.class)
                .setParameter("fechaPublicacion", fecha).getResultList()) {
            conocidos.add(n.getOficio());
        }
        boolean completo = true;
        for (String edicion : DofParser.EDICIONES) {
            String html;
            try {
                html = DofHttp.get(DofParser.urlIndice(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1,
                        cal.get(Calendar.DAY_OF_MONTH), edicion));
            } catch (IOException ex) {
                LOG.log(Level.WARNING, "CTR-12: no se pudo leer el índice del DOF {0} {1}: {2}",
                        new Object[]{fecha, edicion, ex.getMessage()});
                completo = false;
                continue;
            }
            for (DofParser.NotaDof nota : DofParser.notasDelIndice(html)) {
                if (!nota.getTitulo().toLowerCase().startsWith("oficio")) {
                    continue;
                }
                String digitos = DofParser.digitosOficio(nota.getTitulo());
                if (!digitos.isEmpty() && conocidos.add(digitos)) {
                    guardar(digitos, fecha, edicion, nota.getCodigo(), nota.getTitulo(), RnGcListaNegraDofTbl.RESUELTO);
                }
            }
        }
        em.flush();
        return completo;
    }

    private void guardarNota(String digitos, Date fecha, String edicion, String codigo, String titulo) {
        if (!digitos.isEmpty() && buscarNota(digitos, fecha) == null) {
            guardar(digitos, fecha, edicion, codigo, titulo, RnGcListaNegraDofTbl.RESUELTO);
            em.flush();
        }
    }

    private void guardar(String digitos, Date fecha, String edicion, String codigo, String titulo, String resuelto) {
        RnGcListaNegraDofTbl n = new RnGcListaNegraDofTbl();
        n.setOficio(digitos.length() > 60 ? digitos.substring(0, 60) : digitos);
        n.setFechaPublicacion(fecha);
        n.setEdicion(edicion);
        n.setCodigoNota(codigo);
        n.setTitulo(titulo);
        n.setResuelto(resuelto);
        n.setFechaConsulta(new Date());
        em.persist(n);
    }

    private static Date parsear(String ddMmAaaa) {
        if (ddMmAaaa == null || !ddMmAaaa.trim().matches("\\d{2}/\\d{2}/\\d{4}")) {
            return null;
        }
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy");
        f.setLenient(false);
        try {
            return f.parse(ddMmAaaa.trim());
        } catch (ParseException ex) {
            return null;
        }
    }
}
