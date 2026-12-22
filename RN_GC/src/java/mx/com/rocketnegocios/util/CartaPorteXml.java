package mx.com.rocketnegocios.util;

import mx.com.rocketnegocios.entities.RnGcCpConductoresTbl;
import mx.com.rocketnegocios.entities.RnGcCpSegurosTbl;
import mx.com.rocketnegocios.entities.RnGcCpTiporemolquesatTbl;
import mx.com.rocketnegocios.entities.RnGcCpUnidadesTbl;
import mx.com.rocketnegocios.entities.RnGcProductserviciosTbl;
import org.w3c.dom.Element;

/**
 * Nodos del complemento Carta Porte 3.1 que son iguales en el ingreso y en el traslado. Las reglas que
 * deben cumplir los datos se revisan antes, en {@link MercanciaCartaPorte}.
 */
public final class CartaPorteXml {

    private static final String PREFIJO = "cartaporte31:";
    /** Largo máximo de DescripEmbalaje en el XSD. */
    private static final int MAX_EMBALAJE = 100;

    private CartaPorteXml() {
    }

    /** MaterialPeligroso y, si es «Sí», su clave y su embalaje. */
    public static void materialPeligroso(Element mercancia, RnGcProductserviciosTbl producto) {
        String valor = MercanciaCartaPorte.materialPeligroso(producto);
        if (valor == null) {
            return;
        }
        mercancia.setAttribute("MaterialPeligroso", valor);
        if (producto.isMaterialPeligroso()) {
            mercancia.setAttribute("CveMaterialPeligroso", producto.getMaterialPeligrosoId().getClave());
            mercancia.setAttribute("Embalaje", producto.getEmbalajeId().getClave());
            String descripcion = producto.getEmbalajeId().getDescripcion();
            if (descripcion != null && !descripcion.trim().isEmpty()) {
                descripcion = descripcion.trim();
                mercancia.setAttribute("DescripEmbalaje",
                        descripcion.length() > MAX_EMBALAJE ? descripcion.substring(0, MAX_EMBALAJE).trim() : descripcion);
            }
        }
    }

    /** Seguros: el de medio ambiente solo va cuando alguna mercancía es material peligroso. */
    public static void seguros(Element autotransporte, RnGcCpSegurosTbl seguro, boolean hayMaterialPeligroso) {
        Element seguros = hijo(autotransporte, "Seguros");
        seguros.setAttribute("AseguraRespCivil", seguro.getNombreAseguradora());
        seguros.setAttribute("PolizaRespCivil", seguro.getPoliza());
        if (hayMaterialPeligroso) {
            seguros.setAttribute("AseguraMedAmbiente", seguro.getAseguradoraMedAmbiente().trim());
            seguros.setAttribute("PolizaMedAmbiente", seguro.getPolizaMedAmbiente().trim());
        }
    }

    /** Hasta dos remolques; sin remolque no se escribe el nodo. */
    public static void remolques(Element autotransporte, RnGcCpUnidadesTbl unidad) {
        if (!MercanciaCartaPorte.llevaRemolque(unidad)) {
            return;
        }
        Element remolques = hijo(autotransporte, "Remolques");
        remolque(remolques, unidad.getTipoRemolqueId(), unidad.getPlacasRemolque1());
        if (MercanciaCartaPorte.llevaSegundoRemolque(unidad)) {
            remolque(remolques, unidad.getTipoRemolque2Id(), unidad.getPlacasRemolque2());
        }
    }

    private static void remolque(Element remolques, RnGcCpTiporemolquesatTbl tipo, String placas) {
        Element remolque = hijo(remolques, "Remolque");
        remolque.setAttribute("SubTipoRem", tipo.getClave());
        remolque.setAttribute("Placa", placas);
    }

    /** El operador y, si la unidad no es del emisor, su propietario o arrendador con las partes que son suyas. */
    public static void figuras(Element cartaPorte, RnGcCpConductoresTbl operador, RnGcCpUnidadesTbl unidad) {
        Element figuras = hijo(cartaPorte, "FiguraTransporte");
        Element figura = hijo(figuras, "TiposFigura");
        figura.setAttribute("TipoFigura", operador.getClaveFigura());
        figura.setAttribute("RFCFigura", operador.getRfc());
        figura.setAttribute("NumLicencia", operador.getNumeroLicencia());
        figura.setAttribute("NombreFigura", operador.getNombre() + " " + operador.getApellidoPaterno() + " " + operador.getApellidoMaterno());
        if (MercanciaCartaPorte.llevaPropietario(unidad)) {
            Element propietario = hijo(figuras, "TiposFigura");
            propietario.setAttribute("TipoFigura", unidad.getClaveFiguraPropietario());
            propietario.setAttribute("RFCFigura", unidad.getRfcPropietario().trim());
            propietario.setAttribute("NombreFigura", unidad.getNombrePropietario().trim());
            for (String parte : unidad.getPartesPropietarioLista()) {
                hijo(propietario, "PartesTransporte").setAttribute("ParteTransporte", parte);
            }
        }
    }

    private static Element hijo(Element padre, String nombre) {
        Element hijo = padre.getOwnerDocument().createElement(PREFIJO + nombre);
        padre.appendChild(hijo);
        return hijo;
    }
}
