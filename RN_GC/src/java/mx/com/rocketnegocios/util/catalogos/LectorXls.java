package mx.com.rocketnegocios.util.catalogos;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.hssf.eventusermodel.HSSFEventFactory;
import org.apache.poi.hssf.eventusermodel.HSSFListener;
import org.apache.poi.hssf.eventusermodel.HSSFRequest;
import org.apache.poi.hssf.record.BOFRecord;
import org.apache.poi.hssf.record.BoundSheetRecord;
import org.apache.poi.hssf.record.CellValueRecordInterface;
import org.apache.poi.hssf.record.EOFRecord;
import org.apache.poi.hssf.record.LabelSSTRecord;
import org.apache.poi.hssf.record.NumberRecord;
import org.apache.poi.hssf.record.RKRecord;
import org.apache.poi.hssf.record.Record;
import org.apache.poi.hssf.record.SSTRecord;
import org.apache.poi.poifs.filesystem.NPOIFSFileSystem;

/**
 * Lee un .xls por partes, fila por fila. El catálogo del CFDI pesa casi 50 MB y abrirlo completo con
 * {@code HSSFWorkbook} pide varias veces ese tamaño de memoria.
 */
public final class LectorXls {

    /** Recibe las filas con datos, en orden. */
    public interface Filas {

        /** {@code celdas}: texto de cada columna, {@code null} si está vacía. Los números van sin ceros a la izquierda. */
        void fila(String hoja, List<String> celdas);
    }

    private LectorXls() {
    }

    public static void leer(File xls, Filas filas) throws IOException {
        try (NPOIFSFileSystem fs = new NPOIFSFileSystem(xls, true);
                InputStream libro = fs.createDocumentInputStream("Workbook")) {
            HSSFRequest pedido = new HSSFRequest();
            pedido.addListenerForAllRecords(new Lectura(filas));
            new HSSFEventFactory().processEvents(pedido, libro);
        }
    }

    private static final class Lectura implements HSSFListener {

        private final Filas filas;
        private final List<BoundSheetRecord> hojas = new ArrayList<>();
        private List<BoundSheetRecord> enOrden;
        private SSTRecord textos;
        private int indice = -1;
        private String hoja;
        private int renglon = -1;
        private List<String> celdas = new ArrayList<>();

        Lectura(Filas filas) {
            this.filas = filas;
        }

        @Override
        public void processRecord(Record r) {
            if (r instanceof BoundSheetRecord) {
                hojas.add((BoundSheetRecord) r);
            } else if (r instanceof SSTRecord) {
                textos = (SSTRecord) r;
            } else if (r instanceof BOFRecord) {
                if (((BOFRecord) r).getType() == BOFRecord.TYPE_WORKSHEET) {
                    if (enOrden == null) {
                        enOrden = java.util.Arrays.asList(BoundSheetRecord.orderByBofPosition(hojas));
                    }
                    hoja = enOrden.get(++indice).getSheetname();
                }
            } else if (r instanceof EOFRecord) {
                entregar();
                hoja = null;
            } else if (hoja != null) {
                if (r instanceof LabelSSTRecord) {
                    poner((CellValueRecordInterface) r, textos.getString(((LabelSSTRecord) r).getSSTIndex()).getString());
                } else if (r instanceof NumberRecord) {
                    poner((CellValueRecordInterface) r, numero(((NumberRecord) r).getValue()));
                } else if (r instanceof RKRecord) {
                    poner((CellValueRecordInterface) r, numero(((RKRecord) r).getRKNumber()));
                }
            }
        }

        private void poner(CellValueRecordInterface celda, String valor) {
            if (celda.getRow() != renglon) {
                entregar();
                renglon = celda.getRow();
            }
            while (celdas.size() <= celda.getColumn()) {
                celdas.add(null);
            }
            String limpio = valor == null ? "" : valor.trim();
            celdas.set(celda.getColumn(), limpio.isEmpty() ? null : limpio);
        }

        private void entregar() {
            if (!celdas.isEmpty()) {
                filas.fila(hoja, celdas);
            }
            celdas = new ArrayList<>();
            renglon = -1;
        }

        private static String numero(double valor) {
            return BigDecimal.valueOf(valor).stripTrailingZeros().toPlainString();
        }
    }
}
