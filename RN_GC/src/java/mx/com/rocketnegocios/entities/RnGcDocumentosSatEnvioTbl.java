package mx.com.rocketnegocios.entities;

import java.io.Serializable;
import java.util.Date;
import javax.persistence.Basic;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.NamedQueries;
import javax.persistence.NamedQuery;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import javax.xml.bind.annotation.XmlRootElement;

/**
 * Envío programado por usuario de la Constancia de situación fiscal y la
 * Opinión de cumplimiento a su correo, una vez al mes ({@link #diaMes} a las
 * {@link #hora}:00). Las reglas están en {@code PlanEnvioDocumentosSat}.
 *
 * <p>Mientras se generan los documentos, {@link #loteEnCurso} guarda el lote de
 * {@code rn_gc_documentos_sat_job_tbl}; {@link #ronda} y {@link #pendientes}
 * llevan los reintentos de una ronda fallida.
 */
@Entity
@Table(name = "rn_gc_documentos_sat_envio_tbl")
@XmlRootElement
@NamedQueries({
    @NamedQuery(name = "RnGcDocumentosSatEnvioTbl.findByUsuarioId", query = "SELECT r FROM RnGcDocumentosSatEnvioTbl r WHERE r.usuariosId.id = :usuarioId")
    , @NamedQuery(name = "RnGcDocumentosSatEnvioTbl.findPorEnviar", query = "SELECT r FROM RnGcDocumentosSatEnvioTbl r WHERE r.activo = true AND r.loteEnCurso IS NULL AND r.siguienteEnvio <= :ahora ORDER BY r.siguienteEnvio, r.id")
    , @NamedQuery(name = "RnGcDocumentosSatEnvioTbl.findEnCurso", query = "SELECT r FROM RnGcDocumentosSatEnvioTbl r WHERE r.loteEnCurso IS NOT NULL ORDER BY r.id")})
public class RnGcDocumentosSatEnvioTbl implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "Id")
    private Integer id;
    @JoinColumn(name = "usuarios_Id", referencedColumnName = "Id")
    @ManyToOne(optional = false)
    private RnGcUsuariosTbl usuariosId;
    /** Interruptor del usuario: apagado no se envía nada. */
    @Basic(optional = false)
    @Column(name = "activo")
    private boolean activo;
    /** Día del mes, de 1 a 28. */
    @Basic(optional = false)
    @Column(name = "diaMes")
    private int diaMes;
    /** Hora del día, de 0 a 23. */
    @Basic(optional = false)
    @Column(name = "hora")
    private int hora;
    @Basic(optional = false)
    @Column(name = "constancia")
    private boolean constancia;
    @Basic(optional = false)
    @Column(name = "opinion")
    private boolean opinion;
    /** Cuándo se manda a generar la siguiente ronda; null si está apagado. */
    @Column(name = "siguienteEnvio")
    @Temporal(TemporalType.TIMESTAMP)
    private Date siguienteEnvio;
    /** Intentos hechos en el periodo en curso; 0 si no hay periodo en curso. */
    @Basic(optional = false)
    @Column(name = "ronda")
    private int ronda;
    /** Tipos que faltan en el periodo en curso, separados por coma (CONSTANCIA,OPINION). */
    @Size(max = 40)
    @Column(name = "pendientes")
    private String pendientes;
    @Size(max = 36)
    @Column(name = "loteEnCurso")
    private String loteEnCurso;
    /** Ids de los trabajos LISTO del periodo que esperan a los demás para ir en un solo correo. */
    @Size(max = 100)
    @Column(name = "listos")
    private String listos;
    /** Fecha programada con la que empezó el periodo en curso; null si no hay periodo en curso. */
    @Column(name = "inicioPeriodo")
    @Temporal(TemporalType.TIMESTAMP)
    private Date inicioPeriodo;
    /** Ya se avisó en este periodo de algo que el usuario debe arreglar. */
    @Basic(optional = false)
    @Column(name = "avisoArreglo")
    private boolean avisoArreglo;
    @Column(name = "ultimoEnvio")
    @Temporal(TemporalType.TIMESTAMP)
    private Date ultimoEnvio;
    /** Qué pasó en la última ronda, para mostrarlo en la pantalla. */
    @Size(max = 500)
    @Column(name = "ultimoResultado")
    private String ultimoResultado;
    @Basic(optional = false)
    @NotNull
    @Column(name = "creadoPor")
    private int creadoPor;
    @Basic(optional = false)
    @NotNull
    @Column(name = "fechaCreacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;
    @Basic(optional = false)
    @NotNull
    @Column(name = "ultimaActualizacionPor")
    private int ultimaActualizacionPor;
    @Basic(optional = false)
    @NotNull
    @Column(name = "ultimaFechaActualizacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date ultimaFechaActualizacion;

    public RnGcDocumentosSatEnvioTbl() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public RnGcUsuariosTbl getUsuariosId() {
        return usuariosId;
    }

    public void setUsuariosId(RnGcUsuariosTbl usuariosId) {
        this.usuariosId = usuariosId;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public int getDiaMes() {
        return diaMes;
    }

    public void setDiaMes(int diaMes) {
        this.diaMes = diaMes;
    }

    public int getHora() {
        return hora;
    }

    public void setHora(int hora) {
        this.hora = hora;
    }

    public boolean isConstancia() {
        return constancia;
    }

    public void setConstancia(boolean constancia) {
        this.constancia = constancia;
    }

    public boolean isOpinion() {
        return opinion;
    }

    public void setOpinion(boolean opinion) {
        this.opinion = opinion;
    }

    public Date getSiguienteEnvio() {
        return siguienteEnvio;
    }

    public void setSiguienteEnvio(Date siguienteEnvio) {
        this.siguienteEnvio = siguienteEnvio;
    }

    public int getRonda() {
        return ronda;
    }

    public void setRonda(int ronda) {
        this.ronda = ronda;
    }

    public String getPendientes() {
        return pendientes;
    }

    public void setPendientes(String pendientes) {
        this.pendientes = pendientes;
    }

    public String getLoteEnCurso() {
        return loteEnCurso;
    }

    public void setLoteEnCurso(String loteEnCurso) {
        this.loteEnCurso = loteEnCurso;
    }

    public String getListos() {
        return listos;
    }

    public void setListos(String listos) {
        this.listos = listos;
    }

    public Date getInicioPeriodo() {
        return inicioPeriodo;
    }

    public void setInicioPeriodo(Date inicioPeriodo) {
        this.inicioPeriodo = inicioPeriodo;
    }

    public boolean isAvisoArreglo() {
        return avisoArreglo;
    }

    public void setAvisoArreglo(boolean avisoArreglo) {
        this.avisoArreglo = avisoArreglo;
    }

    public Date getUltimoEnvio() {
        return ultimoEnvio;
    }

    public void setUltimoEnvio(Date ultimoEnvio) {
        this.ultimoEnvio = ultimoEnvio;
    }

    public String getUltimoResultado() {
        return ultimoResultado;
    }

    public void setUltimoResultado(String ultimoResultado) {
        // La columna es de 500; los motivos de error pueden sumar más.
        this.ultimoResultado = ultimoResultado != null && ultimoResultado.length() > 500
                ? ultimoResultado.substring(0, 500) : ultimoResultado;
    }

    public int getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(int creadoPor) {
        this.creadoPor = creadoPor;
    }

    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public int getUltimaActualizacionPor() {
        return ultimaActualizacionPor;
    }

    public void setUltimaActualizacionPor(int ultimaActualizacionPor) {
        this.ultimaActualizacionPor = ultimaActualizacionPor;
    }

    public Date getUltimaFechaActualizacion() {
        return ultimaFechaActualizacion;
    }

    public void setUltimaFechaActualizacion(Date ultimaFechaActualizacion) {
        this.ultimaFechaActualizacion = ultimaFechaActualizacion;
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof RnGcDocumentosSatEnvioTbl)) {
            return false;
        }
        RnGcDocumentosSatEnvioTbl other = (RnGcDocumentosSatEnvioTbl) object;
        return id != null && id.equals(other.id);
    }

    @Override
    public String toString() {
        return "mx.com.rocketnegocios.entities.RnGcDocumentosSatEnvioTbl[ id=" + id + " ]";
    }
}
