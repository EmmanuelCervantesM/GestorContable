package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import mx.com.rocketnegocios.entities.RnGcCpUnidadesTbl;
import mx.com.rocketnegocios.entities.RnGcProductserviciosTbl;

/**
 * Reglas de la mercancía en el complemento Carta Porte 3.1.
 *
 * <p>MaterialPeligroso: según el catálogo c_ClaveProdServCP, si la clave no es de material
 * peligroso (0) el atributo no debe existir; si puede serlo («0,1») o lo es (1), va «Sí» o «No», y con
 * «Sí» van su CveMaterialPeligroso y su Embalaje. El producto lo marca en su campo {@code peligroso}
 * ("1" = sí, "0" o vacío = no).</p>
 */
public final class MercanciaCartaPorte {

    /** Aviso cuando la unidad no tiene capturado el peso del vehículo. */
    public static final String SIN_PESO_VEHICULAR = "La unidad no tiene el peso del vehículo. Captúrelo en Unidades "
            + "(en toneladas, sin carga): la carta porte lo necesita para el peso bruto vehicular.";

    /** Claves de servicio que admite una factura de ingreso con carta porte (CP109, matriz de errores de Carta Porte 3.1). */
    private static final java.util.Set<String> SERVICIOS_INGRESO = new java.util.HashSet<>(java.util.Arrays.asList(
            "78101500", "78101501", "78101502", "78101503", "78101600", "78101601", "78101602", "78101603", "78101604",
            "78101700", "78101701", "78101702", "78101703", "78101704", "78101705", "78101706", "78101800", "78101801",
            "78101802", "78101803", "78101804", "78101806", "78101807", "78101900", "78101901", "78101902", "78101903",
            "78101904", "78101905", "78102200", "78102201", "78102203", "78102204", "78102205", "78121603", "78141500",
            "78141501", "84121806", "92121800", "92121801", "92121802"));

    /** Transporte intermodal: pide más de un modo de transporte (CP110) y el sistema solo manda autotransporte. */
    private static final java.util.Set<String> SERVICIOS_INTERMODAL = new java.util.HashSet<>(java.util.Arrays.asList(
            "78101900", "78101901", "78101902", "78101903", "78101904"));

    /** Claves de c_ClaveProdServCP con «Material Peligroso» 1 y «0,1» (materialPeligrosoSat.properties). */
    private static final java.util.Set<String> SIEMPRE_PELIGROSO;
    private static final java.util.Set<String> PUEDE_SER_PELIGROSO;

    static {
        java.util.ResourceBundle catalogo = java.util.ResourceBundle.getBundle("mx.com.rocketnegocios.util.materialPeligrosoSat");
        SIEMPRE_PELIGROSO = new java.util.HashSet<>(java.util.Arrays.asList(catalogo.getString("siempre").split(",")));
        PUEDE_SER_PELIGROSO = new java.util.HashSet<>(java.util.Arrays.asList(catalogo.getString("opcional").split(",")));
    }

    private static final java.util.regex.Pattern RFC = java.util.regex.Pattern.compile("[A-ZÑ&]{3,4}\\d{6}[A-Z\\d]{3}");

    private MercanciaCartaPorte() {
    }

    /** Aviso si los conceptos de una factura de ingreso con carta porte no llevan el servicio de transporte; null si están bien. */
    public static String errorServicioIngreso(java.util.List<String> clavesProdServ) {
        boolean lleva = false;
        for (String clave : clavesProdServ) {
            if (SERVICIOS_INTERMODAL.contains(clave)) {
                return "La clave " + clave + " es de transporte intermodal y pide más de un modo de transporte; "
                        + "el sistema solo maneja autotransporte. Use otra clave de flete, por ejemplo 78101802.";
            }
            lleva |= SERVICIOS_INGRESO.contains(clave);
        }
        return lleva ? null : "La factura de ingreso con carta porte debe llevar un concepto de servicio de transporte, "
                + "por ejemplo 78101802 (CP109 del SAT).";
    }

    /** Valor del atributo MaterialPeligroso, o null si no se debe escribir. */
    public static String materialPeligroso(RnGcProductserviciosTbl producto) {
        if (producto.isMaterialPeligroso()) {
            return "Sí";
        }
        String clave = producto.getClaveProductServ();
        return SIEMPRE_PELIGROSO.contains(clave) || PUEDE_SER_PELIGROSO.contains(clave) ? "No" : null;
    }

    /** Aviso si la marca del producto no coincide con el catálogo del SAT o le falta su clave o embalaje; null si está bien. */
    public static String errorMaterialPeligroso(RnGcProductserviciosTbl producto) {
        String clave = producto.getClaveProductServ();
        String mercancia = "La mercancía «" + producto.getDescripcion() + "» ";
        if (!producto.isMaterialPeligroso()) {
            return SIEMPRE_PELIGROSO.contains(clave) ? mercancia + "tiene la clave " + clave
                    + ", que el SAT considera material peligroso: márquela en Productos y Servicios" : null;
        }
        if (!SIEMPRE_PELIGROSO.contains(clave) && !PUEDE_SER_PELIGROSO.contains(clave)) {
            return mercancia + "está marcada como material peligroso, pero su clave " + clave
                    + " no aparece como tal en el catálogo de carta porte del SAT: quite la marca o corrija la clave en Productos y Servicios";
        }
        if (producto.getMaterialPeligrosoId() == null) {
            return mercancia + "necesita su clave de material peligroso: captúrela en Productos y Servicios";
        }
        return producto.getEmbalajeId() == null
                ? mercancia + "necesita su tipo de embalaje: captúrelo en Productos y Servicios" : null;
    }

    /** Si alguna mercancía va como material peligroso. */
    public static boolean hayMaterialPeligroso(java.util.List<mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl> mercancias) {
        for (mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl mercancia : mercancias) {
            if (mercancia.getProductoId() != null && mercancia.getProductoId().isMaterialPeligroso()) {
                return true;
            }
        }
        return false;
    }

    /** Con material peligroso, el seguro de la unidad debe traer la aseguradora y la póliza de medio ambiente. */
    public static String errorSeguroAmbiental(RnGcCpUnidadesTbl unidad,
            java.util.List<mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl> mercancias) {
        if (!hayMaterialPeligroso(mercancias) || unidad.getSeguroId() == null) {
            return null;
        }
        return vacio(unidad.getSeguroId().getAseguradoraMedAmbiente()) || vacio(unidad.getSeguroId().getPolizaMedAmbiente())
                ? "Se transporta material peligroso: capture en el seguro de la unidad la aseguradora y la póliza de medio ambiente"
                : null;
    }

    /**
     * El código postal debe ser del estado y municipio del domicilio según c_CodigoPostal (error CP147 de la
     * matriz de Carta Porte 3.1). El catálogo trae códigos sin municipio: en esos solo se compara el estado.
     *
     * @param lugar «origen» o «destino N», para el aviso
     * @param catalogo renglones de c_CodigoPostal con ese código
     */
    public static String errorCodigoPostal(String lugar, String codigoPostal, String estado, String municipio,
            java.util.List<mx.com.rocketnegocios.entities.RnGcCodigospostalesTbl> catalogo) {
        String aviso = "Carta porte, " + lugar + ": el código postal " + codigoPostal;
        if (catalogo == null || catalogo.isEmpty()) {
            return aviso + " no está en el catálogo del SAT";
        }
        String estadoSat = catalogo.get(0).getCEstado();
        if (!estadoSat.equals(estado)) {
            return aviso + " es del estado " + estadoSat + ", no de " + estado;
        }
        String municipioSat = catalogo.get(0).getCMunicipio();
        if (vacio(municipioSat) || tresDigitos(municipioSat).equals(tresDigitos(municipio))) {
            return null;
        }
        return aviso + " es del municipio " + tresDigitos(municipioSat) + ", no del " + municipio;
    }

    /** c_Municipio va con tres dígitos; la tabla de códigos postales lo guarda sin ceros. */
    private static String tresDigitos(String clave) {
        String limpia = clave == null ? "" : clave.trim();
        return limpia.length() >= 3 ? limpia : "000".substring(limpia.length()) + limpia;
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }

    /**
     * Valor del atributo PesoBrutoVehicular: peso del vehículo más el de la carga, en toneladas y con
     * 2 decimales (instructivo de llenado del complemento Carta Porte 3.1, autotransporte).
     *
     * @param pesoVehiculoToneladas peso del vehículo sin carga, con sus remolques
     * @param cargaKg suma del peso de las mercancías
     */
    public static String pesoBrutoVehicular(double pesoVehiculoToneladas, double cargaKg) {
        return BigDecimal.valueOf(cargaKg).movePointLeft(3).add(BigDecimal.valueOf(pesoVehiculoToneladas))
                .setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /** Aviso si falta el peso del vehículo, o null si está capturado. */
    public static String errorPesoVehicular(Double pesoVehiculoToneladas) {
        return pesoVehiculoToneladas == null || pesoVehiculoToneladas <= 0 ? SIN_PESO_VEHICULAR : null;
    }

    /** Peso total de la carga en kg: cantidad por el peso del producto de cada mercancía, como en el XML. */
    public static double pesoTotal(java.util.List<mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl> mercancias) {
        double peso = 0;
        for (mx.com.rocketnegocios.entities.RnGcCfdisLineasTbl mercancia : mercancias) {
            if (mercancia.getProductoId() != null) {
                peso += mercancia.getCantidad() * mercancia.getProductoId().getPeso();
            }
        }
        return peso;
    }

    /**
     * En autotransporte al menos una figura debe ser 01, Operador, con su licencia de 6 a 16 caracteres
     * (estándar del complemento Carta Porte 3.1). El propietario o arrendador se captura en la unidad, no como conductor.
     */
    public static String errorOperador(String claveFigura, String licencia) {
        if (!"01".equals(claveFigura)) {
            return "El conductor de la carta porte debe tener la clave de figura 01 (Operador)";
        }
        int largo = licencia == null ? 0 : licencia.trim().length();
        return largo < 6 || largo > 16 ? "La licencia del conductor debe tener de 6 a 16 caracteres" : null;
    }

    /** Si la unidad tiene capturado su remolque: subtipo y placas. */
    public static boolean llevaRemolque(RnGcCpUnidadesTbl unidad) {
        return unidad.getTipoRemolqueId() != null && !vacio(unidad.getPlacasRemolque1());
    }

    /** Si la unidad tiene capturado su segundo remolque (dobles): subtipo y placas. */
    public static boolean llevaSegundoRemolque(RnGcCpUnidadesTbl unidad) {
        return unidad.getTipoRemolque2Id() != null && !vacio(unidad.getPlacasRemolque2());
    }

    /** Si la unidad es de otra persona: tiene elegido propietario (02) o arrendador (03). */
    public static boolean llevaPropietario(RnGcCpUnidadesTbl unidad) {
        return "02".equals(unidad.getClaveFiguraPropietario()) || "03".equals(unidad.getClaveFiguraPropietario());
    }

    /**
     * Propietario o arrendador de la unidad: es opcional, solo va cuando no es el emisor, y pide RFC, nombre y
     * al menos una parte del transporte (instructivo de Carta Porte 3.1 para autotransporte, sección 2.5).
     *
     * @return el aviso, o null si no hay o está completo
     */
    public static String errorPropietario(RnGcCpUnidadesTbl unidad, String rfcEmisor) {
        if (!llevaPropietario(unidad)) {
            return vacio(unidad.getRfcPropietario()) && vacio(unidad.getNombrePropietario()) ? null
                    : "La unidad tiene datos de propietario: elija si es Propietario o Arrendador, o bórrelos";
        }
        if (unidad.getRfcPropietario() == null || !RFC.matcher(unidad.getRfcPropietario().trim()).matches()) {
            return "El RFC del propietario o arrendador de la unidad no es válido";
        }
        if (unidad.getRfcPropietario().trim().equals(rfcEmisor)) {
            return "El propietario o arrendador de la unidad es el mismo emisor: quítelo de la unidad, solo va cuando es otra persona";
        }
        if (vacio(unidad.getNombrePropietario())) {
            return "Capture en la unidad el nombre del propietario o arrendador";
        }
        return unidad.getPartesPropietarioLista().length == 0
                ? "Elija en la unidad las partes del transporte que son del propietario o arrendador" : null;
    }

    /**
     * Remolque contra la columna «Remolque» de c_ConfigAutotransporte: con 1 debe existir, con 0 se omite y
     * con «0,1» es opcional (validaciones del complemento Carta Porte 3.1, Autotransporte:Remolques).
     *
     * @return el aviso, o null si la unidad cumple
     */
    public static String errorRemolque(RnGcCpUnidadesTbl unidad) {
        boolean datosDelSegundo = unidad.getTipoRemolque2Id() != null || !vacio(unidad.getPlacasRemolque2());
        if (datosDelSegundo && !llevaSegundoRemolque(unidad)) {
            return "Capture en la unidad el tipo y las placas del segundo remolque, o quite los dos";
        }
        if (datosDelSegundo && !llevaRemolque(unidad)) {
            return "La unidad tiene segundo remolque: capture también el tipo y las placas del primer remolque";
        }
        if (unidad.getConfigVehiculoId() == null || unidad.getConfigVehiculoId().getRemolque() == null) {
            return null;
        }
        String remolque = unidad.getConfigVehiculoId().getRemolque().trim();
        String clave = unidad.getConfigVehiculoId().getClave();
        if ("1".equals(remolque) && !llevaRemolque(unidad)) {
            return "La configuración " + clave + " lleva remolque: capture en la unidad el tipo y las placas del remolque";
        }
        if ("0".equals(remolque) && llevaRemolque(unidad)) {
            return "La configuración " + clave + " no lleva remolque: quite las placas del remolque o cambie la configuración";
        }
        return null;
    }
}
