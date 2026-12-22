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
import javax.persistence.Lob;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

/**
 * Acuse de cancelación del SAT que regresa el PAC en {@code cancelacion40},
 * ligado al CFDI cancelado. Tabla en {@code test-prod/nomina-catalogos-rev-e.sql}.
 */
@Entity
@Table(name = "rn_gc_acuses_cancelacion_tbl")
public class RnGcAcusesCancelacionTbl implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "Id")
    private Integer id;

    @JoinColumn(name = "cfdi_Id", referencedColumnName = "Id")
    @ManyToOne(optional = false)
    private RnGcCfdisTbl cfdiId;

    @Column(name = "motivo")
    private String motivo;

    @Column(name = "folioSustitucion")
    private String folioSustitucion;

    @Column(name = "codigo")
    private String codigo;

    /** Número de serie del CSD con que se pidió la cancelación; el XML del acuse no lo trae. */
    @Column(name = "numeroCertificado")
    private String numeroCertificado;

    /** Vacío mientras el SAT no entrega el acuse. */
    @Lob
    @Column(name = "acuseXml")
    private byte[] acuseXml;

    @Column(name = "creadoPor")
    private int creadoPor;

    @Column(name = "fechaCreacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public RnGcCfdisTbl getCfdiId() {
        return cfdiId;
    }

    public void setCfdiId(RnGcCfdisTbl cfdiId) {
        this.cfdiId = cfdiId;
    }

    public String getNumeroCertificado() {
        return numeroCertificado;
    }

    public void setNumeroCertificado(String numeroCertificado) {
        this.numeroCertificado = numeroCertificado;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getFolioSustitucion() {
        return folioSustitucion;
    }

    public void setFolioSustitucion(String folioSustitucion) {
        this.folioSustitucion = folioSustitucion;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public byte[] getAcuseXml() {
        return acuseXml;
    }

    public void setAcuseXml(byte[] acuseXml) {
        this.acuseXml = acuseXml;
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

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof RnGcAcusesCancelacionTbl)) {
            return false;
        }
        RnGcAcusesCancelacionTbl other = (RnGcAcusesCancelacionTbl) object;
        return id != null && id.equals(other.id);
    }

    @Override
    public String toString() {
        return "mx.com.rocketnegocios.entities.RnGcAcusesCancelacionTbl[ id=" + id + " ]";
    }
}
