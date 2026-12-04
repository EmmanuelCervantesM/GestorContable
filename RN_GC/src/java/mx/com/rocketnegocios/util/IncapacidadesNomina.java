package mx.com.rocketnegocios.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import mx.com.rocketnegocios.entities.RnGcNomSolicitudesLineasTbl;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * CTR-15.8: escribe el nodo {@code nomina12:Incapacidades} con las incapacidades que captura la
 * plantilla de nómina (columnas U a X: días, tipo e importe). Con la percepción 014 o la deducción
 * 006 el SAT exige ese nodo (NOM86 y NOM94).
 */
public final class IncapacidadesNomina {

    private static final String NS_NOMINA = "http://www.sat.gob.mx/nomina12";

    private IncapacidadesNomina() {
    }

    /**
     * Agrega el nodo al final de {@code nomina}, después de OtrosPagos, como pide el XSD. Las líneas
     * sin tipo de incapacidad se omiten; si no queda ninguna, no agrega nada.
     *
     * @return {@code true} si agregó el nodo.
     */
    public static boolean agregar(Document doc, Element nomina, List<RnGcNomSolicitudesLineasTbl> lineas) {
        if (lineas == null) {
            return false;
        }
        Element incapacidades = null;
        for (RnGcNomSolicitudesLineasTbl linea : lineas) {
            if (linea == null || linea.getTipoIncapacidadId() == null) {
                continue;
            }
            if (incapacidades == null) {
                incapacidades = crear(doc, nomina, "nomina12:Incapacidades");
                nomina.appendChild(incapacidades);
            }
            Element incapacidad = crear(doc, nomina, "nomina12:Incapacidad");
            if (linea.getDiasIncapacidad() != null) {
                incapacidad.setAttribute("DiasIncapacidad", String.valueOf(linea.getDiasIncapacidad()));
            }
            incapacidad.setAttribute("TipoIncapacidad", linea.getTipoIncapacidadId().getCveTipoIncapacidad());
            BigDecimal importe = linea.getTotalGravado();
            if (importe != null) {
                incapacidad.setAttribute("ImporteMonetario", importe.setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
            incapacidades.appendChild(incapacidad);
        }
        return incapacidades != null;
    }

    /** Crea el elemento igual que su padre: con espacio de nombres si el padre lo tiene. */
    private static Element crear(Document doc, Element padre, String nombre) {
        return padre.getNamespaceURI() == null ? doc.createElement(nombre) : doc.createElementNS(NS_NOMINA, nombre);
    }
}
