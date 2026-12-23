package mx.com.rocketnegocios.util.catalogos;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import mx.com.rocketnegocios.entities.RnGcAduanasTbl;
import mx.com.rocketnegocios.entities.RnGcClaveprodservTbl;
import mx.com.rocketnegocios.entities.RnGcClavesunidadesTbl;
import mx.com.rocketnegocios.entities.RnGcCodigospostalesTbl;
import mx.com.rocketnegocios.entities.RnGcCpPaissatTbl;
import mx.com.rocketnegocios.entities.RnGcEstadosTbl;
import mx.com.rocketnegocios.entities.RnGcMonedasTbl;
import mx.com.rocketnegocios.entities.RnGcMunicipiosTbl;
import mx.com.rocketnegocios.entities.RnGcNumpedimentoaduanaTbl;
import mx.com.rocketnegocios.entities.RnGcPatenteaduanalTbl;
import mx.com.rocketnegocios.util.catalogos.CatalogoCfdiSat.Catalogo;
import mx.com.rocketnegocios.util.catalogos.CatalogoCfdiSat.Clave;

/** Cómo se guarda un catálogo del SAT en su tabla: qué columnas se comparan y cómo se escriben. */
public abstract class TablaCatalogo<T> {

    private static final String VERSION_CFDI = "4.0";

    private final Class<T> entidad;
    private final int columnasClave;
    private final String campos;

    /** {@code campos}: primero los de la clave, después los datos y al final la vigencia, si la tabla la tiene. */
    private TablaCatalogo(Class<T> entidad, int columnasClave, String... campos) {
        this.entidad = entidad;
        this.columnasClave = columnasClave;
        this.campos = "p." + String.join(", p.", campos);
    }

    /** Las tablas que llena cada catálogo. {@code estados}: los de México por su clave, para los municipios. */
    public static List<TablaCatalogo<?>> de(Catalogo catalogo, Map<String, RnGcEstadosTbl> estados) {
        switch (catalogo) {
            case PATENTES:
                return Collections.singletonList(new Patentes());
            case PEDIMENTOS:
                return Collections.singletonList(new Pedimentos());
            case MUNICIPIOS:
                return Arrays.asList(new Municipios(estados), new MunicipiosCartaPorte());
            case CODIGOS_POSTALES:
                return Collections.singletonList(new CodigosPostales());
            case MONEDAS:
                return Collections.singletonList(new Monedas());
            case ADUANAS:
                return Collections.singletonList(new Aduanas());
            case PRODUCTOS:
                return Collections.singletonList(new Productos());
            case UNIDADES:
                return Collections.singletonList(new Unidades());
            default:
                throw new IllegalArgumentException(catalogo.name());
        }
    }

    public Class<T> getEntidad() {
        return entidad;
    }

    public int getColumnasClave() {
        return columnasClave;
    }

    /** JPQL con el Id y los campos que se comparan. */
    public String consulta() {
        return "SELECT p.id, " + campos + " FROM " + entidad.getSimpleName() + " p" + filtro();
    }

    public String consultaCuenta() {
        return "SELECT COUNT(p) FROM " + entidad.getSimpleName() + " p" + filtro();
    }

    String filtro() {
        return "";
    }

    /** Si se dan de alta las claves del SAT que no están en la tabla. */
    public boolean agregaNuevas() {
        return true;
    }

    /** Los datos del SAT como los guarda la tabla. */
    public String[] valores(Clave c) {
        return c.getDatos();
    }

    public abstract T nueva(String[] clave, int usuario, Date ahora);

    public abstract void escribir(T fila, String[] valores, Clave c, String version, int usuario, Date ahora);

    /** «001» como «1»: así están municipio y localidad en los códigos postales. */
    static String sinCeros(String numero) {
        return numero == null ? null : numero.replaceFirst("^0+(?=.)", "");
    }

    /** El SAT publica 5 y la tabla guarda «500%». */
    static String porcentaje(String factor) {
        return factor == null ? null : new BigDecimal(factor).movePointRight(2).stripTrailingZeros().toPlainString() + "%";
    }

    /** La columna versionCatalogo es varchar(4): de «131.0» queda «131». */
    static String corta(String version) {
        if (version == null || version.length() <= 4) {
            return version;
        }
        String entera = version.replaceAll("\\..*$", "");
        return entera.length() <= 4 ? entera : null;
    }

    private static final class Patentes extends TablaCatalogo<RnGcPatenteaduanalTbl> {

        Patentes() {
            super(RnGcPatenteaduanalTbl.class, 1, "cPatenteAduanal", "fechaInicioVigencia", "fechaFinVigencia");
        }

        @Override
        public RnGcPatenteaduanalTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcPatenteaduanalTbl p = new RnGcPatenteaduanalTbl();
            p.setCPatenteAduanal(clave[0]);
            p.setCreadoPor(usuario);
            p.setFechaCreacion(ahora);
            return p;
        }

        @Override
        public void escribir(RnGcPatenteaduanalTbl p, String[] v, Clave c, String version, int usuario, Date ahora) {
            p.setFechaInicioVigencia(c.getInicio());
            p.setFechaFinVigencia(c.getFin());
            p.setVersionCFDI(VERSION_CFDI);
            p.setVersionCatalogo(corta(version));
            p.setUltimaActualizacionPor(usuario);
            p.setUltimaFechaActualizacion(ahora);
        }
    }

    private static final class Pedimentos extends TablaCatalogo<RnGcNumpedimentoaduanaTbl> {

        Pedimentos() {
            super(RnGcNumpedimentoaduanaTbl.class, 3, "cAduana", "patente", "ejercicio", "cantidad",
                    "fechaInicioVigencia", "fechaFinVigencia");
        }

        @Override
        public RnGcNumpedimentoaduanaTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcNumpedimentoaduanaTbl p = new RnGcNumpedimentoaduanaTbl();
            p.setCAduana(clave[0]);
            p.setPatente(clave[1]);
            p.setEjercicio(clave[2]);
            p.setCreadoPor(usuario);
            p.setFechaCreacion(ahora);
            return p;
        }

        @Override
        public void escribir(RnGcNumpedimentoaduanaTbl p, String[] v, Clave c, String version, int usuario, Date ahora) {
            p.setCantidad(v[0]);
            p.setFechaInicioVigencia(c.getInicio());
            p.setFechaFinVigencia(c.getFin());
            p.setVersionCFDI(VERSION_CFDI);
            p.setVersionCatalogo(corta(version));
            p.setUltimaActualizacionPor(usuario);
            p.setUltimaFechaActualizacion(ahora);
        }
    }

    private static final class Municipios extends TablaCatalogo<RnGcMunicipiosTbl> {

        private final Map<String, RnGcEstadosTbl> estados;

        Municipios(Map<String, RnGcEstadosTbl> estados) {
            super(RnGcMunicipiosTbl.class, 2, "cMunicipio", "cEstado", "descripcion", "fechaInicioVigencia", "fechaFinVigencia");
            this.estados = estados;
        }

        @Override
        public RnGcMunicipiosTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcEstadosTbl estado = estados.get(clave[1]);
            if (estado == null) {
                throw new IllegalStateException("el estado " + clave[1] + " no está en el catálogo de estados");
            }
            RnGcMunicipiosTbl m = new RnGcMunicipiosTbl();
            m.setCMunicipio(clave[0]);
            m.setCEstado(clave[1]);
            m.setEstadoId(estado);
            m.setCreadoPor(usuario);
            m.setFechaCreacion(ahora);
            return m;
        }

        @Override
        public void escribir(RnGcMunicipiosTbl m, String[] v, Clave c, String version, int usuario, Date ahora) {
            m.setDescripcion(v[0]);
            m.setFechaInicioVigencia(c.getInicio());
            m.setFechaFinVigencia(c.getFin());
            m.setVersionCFDI(VERSION_CFDI);
            m.setVersionCatalogo(corta(version));
            m.setUltimaActualizacionPor(usuario);
            m.setUltimaFechaActualizacion(ahora);
        }
    }

    /** La carta porte tiene países, estados, municipios y localidades en una sola tabla. */
    private static final class MunicipiosCartaPorte extends TablaCatalogo<RnGcCpPaissatTbl> {

        private static final String TIPO = "municipio";

        MunicipiosCartaPorte() {
            super(RnGcCpPaissatTbl.class, 2, "claveMunicipio", "claveEstado", "descripcion", "fechaInicioVigencia", "fechaFinVigencia");
        }

        @Override
        String filtro() {
            return " WHERE p.tipo = '" + TIPO + "'";
        }

        @Override
        public RnGcCpPaissatTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcCpPaissatTbl p = new RnGcCpPaissatTbl();
            p.setTipo(TIPO);
            p.setClavePais("MEX");
            p.setClaveMunicipio(clave[0]);
            p.setClaveEstado(clave[1]);
            p.setCreadoPor(usuario);
            p.setFechaCreacion(ahora);
            return p;
        }

        @Override
        public void escribir(RnGcCpPaissatTbl p, String[] v, Clave c, String version, int usuario, Date ahora) {
            p.setDescripcion(v[0]);
            p.setFechaInicioVigencia(c.getInicio());
            p.setFechaFinVigencia(c.getFin());
            p.setUltimaActualizacionPor(usuario);
            p.setUltimaFechaActualizacion(ahora);
        }
    }

    private static final class CodigosPostales extends TablaCatalogo<RnGcCodigospostalesTbl> {

        CodigosPostales() {
            super(RnGcCodigospostalesTbl.class, 1, "cCodigoPostal", "cEstado", "cMunicipio", "cLocalidad");
        }

        @Override
        public String[] valores(Clave c) {
            String[] v = c.getDatos();
            v[1] = sinCeros(v[1]);
            v[2] = sinCeros(v[2]);
            return v;
        }

        @Override
        public RnGcCodigospostalesTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcCodigospostalesTbl p = new RnGcCodigospostalesTbl();
            p.setCCodigoPostal(clave[0]);
            p.setCreadoPor(usuario);
            p.setFechaCreacion(ahora);
            return p;
        }

        @Override
        public void escribir(RnGcCodigospostalesTbl p, String[] v, Clave c, String version, int usuario, Date ahora) {
            p.setCEstado(v[0]);
            p.setCMunicipio(v[1]);
            p.setCLocalidad(v[2]);
            p.setUltimaActualizacionPor(usuario);
            p.setUltimaFechaActualizacion(ahora);
        }
    }

    private static final class Monedas extends TablaCatalogo<RnGcMonedasTbl> {

        Monedas() {
            super(RnGcMonedasTbl.class, 1, "cMoneda", "descripcion", "decimales", "porcentVariacion",
                    "fechaInicioVigencia", "fechaFinVigencia");
        }

        @Override
        public String[] valores(Clave c) {
            String[] v = c.getDatos();
            v[2] = porcentaje(v[2]);
            return v;
        }

        @Override
        public RnGcMonedasTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcMonedasTbl m = new RnGcMonedasTbl();
            m.setCMoneda(clave[0]);
            m.setCreadoPor(usuario);
            m.setFechaCreacion(ahora);
            return m;
        }

        @Override
        public void escribir(RnGcMonedasTbl m, String[] v, Clave c, String version, int usuario, Date ahora) {
            m.setDescripcion(v[0]);
            m.setDecimales(Integer.parseInt(v[1]));
            m.setPorcentVariacion(v[2]);
            m.setFechaInicioVigencia(c.getInicio());
            m.setFechaFinVigencia(c.getFin());
            m.setUltimaActualizacionPor(usuario);
            m.setUltimaFechaActualizacion(ahora);
        }
    }

    private static final class Aduanas extends TablaCatalogo<RnGcAduanasTbl> {

        Aduanas() {
            super(RnGcAduanasTbl.class, 1, "cAduana", "descricpion", "fechaInicioVigencia", "fechaFinVigencia");
        }

        @Override
        public RnGcAduanasTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcAduanasTbl a = new RnGcAduanasTbl();
            a.setCAduana(Integer.parseInt(clave[0]));
            a.setCreadoPor(usuario);
            a.setFechaCreacion(ahora);
            return a;
        }

        @Override
        public void escribir(RnGcAduanasTbl a, String[] v, Clave c, String version, int usuario, Date ahora) {
            a.setDescricpion(v[0]);
            a.setFechaInicioVigencia(c.getInicio());
            a.setFechaFinVigencia(c.getFin());
            a.setUltimaActualizacionPor(usuario);
            a.setUltimaFechaActualizacion(ahora);
        }
    }

    private static final class Productos extends TablaCatalogo<RnGcClaveprodservTbl> {

        Productos() {
            super(RnGcClaveprodservTbl.class, 1, "cClaveProdServ", "descripcion", "incluirIvaTrasladado", "incluirIEPSTrasladado",
                    "complementoIncluir", "estimuloFranjaFronteriza", "palabrasSimilares", "fechaInicioVigencia", "fechaFinVigencia");
        }

        @Override
        public RnGcClaveprodservTbl nueva(String[] clave, int usuario, Date ahora) {
            RnGcClaveprodservTbl p = new RnGcClaveprodservTbl();
            p.setCClaveProdServ(clave[0]);
            p.setCreadoPor(usuario);
            p.setFechaCreacion(ahora);
            return p;
        }

        @Override
        public void escribir(RnGcClaveprodservTbl p, String[] v, Clave c, String version, int usuario, Date ahora) {
            p.setDescripcion(v[0]);
            p.setIncluirIvaTrasladado(v[1]);
            p.setIncluirIEPSTrasladado(v[2]);
            p.setComplementoIncluir(v[3]);
            p.setEstimuloFranjaFronteriza("1".equals(v[4]));
            p.setPalabrasSimilares(v[5]);
            p.setFechaInicioVigencia(c.getInicio());
            p.setFechaFinVigencia(c.getFin());
            p.setVersionCFDI(VERSION_CFDI);
            p.setVersionCatalogo(corta(version));
            p.setUltimaActualizacionPor(usuario);
            p.setUltimaFechaActualizacion(ahora);
        }
    }

    /** Solo corrige las unidades que ya están: la tabla tiene una selección, no las 2,418 del SAT. */
    private static final class Unidades extends TablaCatalogo<RnGcClavesunidadesTbl> {

        private static final int LARGO_NOMBRE = 100;

        Unidades() {
            super(RnGcClavesunidadesTbl.class, 1, "cClaveUnidadcol", "nombre", "descripcion", "simbolo",
                    "fechaInicioVigencia", "fehaFinVigencia");
        }

        @Override
        public boolean agregaNuevas() {
            return false;
        }

        @Override
        public String[] valores(Clave c) {
            String[] v = c.getDatos();
            v[0] = v[0].length() > LARGO_NOMBRE ? v[0].substring(0, LARGO_NOMBRE) : v[0];
            return v;
        }

        @Override
        public RnGcClavesunidadesTbl nueva(String[] clave, int usuario, Date ahora) {
            throw new UnsupportedOperationException("las unidades no se dan de alta solas");
        }

        @Override
        public void escribir(RnGcClavesunidadesTbl u, String[] v, Clave c, String version, int usuario, Date ahora) {
            u.setNombre(v[0]);
            u.setDescripcion(v[1]);
            u.setSimbolo(v[2]);
            u.setFechaInicioVigencia(c.getInicio());
            u.setFehaFinVigencia(c.getFin());
            u.setUltimaActualizacionPor(usuario);
            u.setUltimaFechaActualizacion(ahora);
        }
    }
}
