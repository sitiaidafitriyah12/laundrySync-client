package util;

import api.LaundryApiClient;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.print.PrinterException;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import model.TransaksiLaundry;

public final class ReportExporter {
    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private ReportExporter() {
    }

    /**
     * Ekspor seluruh transaksi dari API (tanpa terpotong filter UI) ke CSV.
     */
    public static void exportAllTransaksiFromApiAsync(
            Component parent,
            LaundryApiClient api,
            String baseName,
            List<String> headerLines
    ) {
        if (api == null) {
            JOptionPane.showMessageDialog(parent, "Klien API tidak tersedia.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        File target = chooseCsvFile(parent, baseName);
        if (target == null) return;

        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() throws Exception {
                List<TransaksiLaundry> rows = api.getTransaksi("");
                try (BufferedWriter bw = newWriter(target)) {
                    writeHeaderBlock(bw, headerLines);
                    writeRow(bw, new String[]{
                            "ID Transaksi", "Pelanggan", "Total Biaya", "Status Proses",
                            "Status Bayar", "Dibayar", "Sisa Tagihan", "Waktu Pembayaran", "Waktu Pengambilan"
                    });

                    long sumTotal = 0;
                    long sumDibayar = 0;
                    for (TransaksiLaundry t : rows) {
                        long sisa = Math.max(0L, t.getTotalBiaya() - t.getDibayar());
                        sumTotal += t.getTotalBiaya();
                        sumDibayar += t.getDibayar();
                        writeRow(bw, new String[]{
                                t.getIdTransaksi(),
                                t.getPelanggan(),
                                String.valueOf(t.getTotalBiaya()),
                                t.getStatusProses(),
                                t.getStatusBayar(),
                                String.valueOf(t.getDibayar()),
                                String.valueOf(sisa),
                                t.getWaktuPembayaran(),
                                t.getWaktuPengambilan()
                        });
                    }

                    bw.newLine();
                    writeRow(bw, new String[]{"Total Baris", String.valueOf(rows.size())});
                    writeRow(bw, new String[]{"Total Biaya", String.valueOf(sumTotal)});
                    writeRow(bw, new String[]{"Total Dibayar", String.valueOf(sumDibayar)});
                    return rows.size();
                }
            }

            @Override
            protected void done() {
                showExportResult(parent, target, this, "transaksi");
            }
        };
        worker.execute();
    }

    /**
     * Ekspor laporan periode penuh dari endpoint GET /laporan (bukan sekadar tblLaporan).
     */
    public static void exportLaporanPeriodeFromApiAsync(
            Component parent,
            LaundryApiClient api,
            String dari,
            String sampai,
            String baseName
    ) {
        if (api == null) {
            JOptionPane.showMessageDialog(parent, "Klien API tidak tersedia.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        File target = chooseCsvFile(parent, baseName);
        if (target == null) return;

        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() throws Exception {
                String rawJson = api.getLaporanRaw(dari, sampai);
                List<String[]> parsedRows = extractLaporanItems(rawJson);

                try (BufferedWriter bw = newWriter(target)) {
                    writeHeaderBlock(bw, List.of(
                            "Laporan Transaksi Per Periode",
                            "Periode: " + dari + " s/d " + sampai,
                            "Diekspor: " + LocalDateTime.now()
                    ));
                    writeRow(bw, new String[]{
                            "ID Transaksi", "Tanggal Masuk", "Pelanggan", "Status Proses",
                            "Status Bayar", "Dibayar", "Total Biaya", "Waktu Pembayaran", "Waktu Pengambilan"
                    });

                    for (String[] row : parsedRows) {
                        writeRow(bw, row);
                    }

                    String jumlah = extractJsonValue(rawJson, "jumlah_transaksi", String.valueOf(parsedRows.size()));
                    String tagihan = extractJsonValue(rawJson, "total_tagihan", "0");
                    String pendapatan = extractJsonValue(rawJson, "total_pendapatan", "0");

                    bw.newLine();
                    writeRow(bw, new String[]{"Jumlah Transaksi", jumlah});
                    writeRow(bw, new String[]{"Total Tagihan", tagihan});
                    writeRow(bw, new String[]{"Total Pendapatan", pendapatan});
                    return parsedRows.size();
                }
            }

            @Override
            protected void done() {
                showExportResult(parent, target, this, "baris laporan");
            }
        };
        worker.execute();
    }

    /**
     * Cetak / Save PDF tabel lengkap (membuat JTable sementara jika kolom export lebih banyak).
     */
    public static void printAllTransaksiFromApi(
            Component parent,
            LaundryApiClient api,
            String title,
            String footerInfo
    ) {
        if (api == null) {
            JOptionPane.showMessageDialog(parent, "Klien API tidak tersedia.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        SwingWorker<DefaultTableModel, Void> worker = new SwingWorker<>() {
            @Override
            protected DefaultTableModel doInBackground() throws Exception {
                List<TransaksiLaundry> rows = api.getTransaksi("");
                String[] cols = {
                        "ID", "Pelanggan", "Total", "Proses", "Bayar", "Dibayar", "Wkt Bayar", "Wkt Ambil"
                };
                DefaultTableModel model = new DefaultTableModel(cols, 0);
                for (TransaksiLaundry t : rows) {
                    model.addRow(new Object[]{
                            t.getIdTransaksi(),
                            t.getPelanggan(),
                            t.getTotalBiaya(),
                            t.getStatusProses(),
                            t.getStatusBayar(),
                            t.getDibayar(),
                            t.getWaktuPembayaran(),
                            t.getWaktuPengambilan()
                    });
                }
                return model;
            }

            @Override
            protected void done() {
                try {
                    DefaultTableModel fullModel = get();
                    JTable tempTable = new JTable(fullModel);
                    printTableReport(parent, tempTable, title, footerInfo);
                } catch (Exception ex) {
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(parent, "Gagal menyiapkan data cetak: " + msg, "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    /**
     * Fallback ekspor dari JTable yang sedang tampil (tetap menyertakan header metadata).
     */
    public static void exportTableToCsvAsync(
            Component parent,
            JTable table,
            String baseName,
            List<String> summaryLines
    ) {
        if (table == null || table.getModel() == null) {
            JOptionPane.showMessageDialog(parent, "Tabel laporan tidak tersedia.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        File target = chooseCsvFile(parent, baseName);
        if (target == null) return;

        TableModel model = table.getModel();

        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() throws Exception {
                try (BufferedWriter bw = newWriter(target)) {
                    int cols = model.getColumnCount();
                    String[] headers = new String[cols];
                    for (int c = 0; c < cols; c++) {
                        headers[c] = model.getColumnName(c);
                    }
                    writeRow(bw, headers);

                    int rows = model.getRowCount();
                    for (int r = 0; r < rows; r++) {
                        String[] rowVals = new String[cols];
                        for (int c = 0; c < cols; c++) {
                            Object val = model.getValueAt(r, c);
                            rowVals[c] = val == null ? "" : String.valueOf(val);
                        }
                        writeRow(bw, rowVals);
                    }

                    if (summaryLines != null && !summaryLines.isEmpty()) {
                        bw.newLine();
                        for (String line : summaryLines) {
                            writeRow(bw, new String[]{line});
                        }
                    }
                    return rows;
                }
            }

            @Override
            protected void done() {
                showExportResult(parent, target, this, "baris");
            }
        };
        worker.execute();
    }

    public static void printTableReport(Component parent, JTable table, String title, String footerInfo) {
        if (table == null) {
            JOptionPane.showMessageDialog(parent, "Tabel tidak tersedia untuk dicetak.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            MessageFormat header = new MessageFormat(title);
            MessageFormat footer = new MessageFormat(footerInfo + " | Halaman {0}");
            boolean done = table.print(JTable.PrintMode.FIT_WIDTH, header, footer);
            if (done) {
                JOptionPane.showMessageDialog(parent, "Proses cetak / simpan PDF selesai.", "Sukses", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(parent, "Gagal mencetak report: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void exportRingkasanCsv(Component parent, List<String[]> rows, String baseName) {
        File target = chooseCsvFile(parent, baseName);
        if (target == null) return;

        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override
            protected Integer doInBackground() throws Exception {
                try (BufferedWriter bw = newWriter(target)) {
                    writeRow(bw, new String[]{"Metrik", "Nilai"});
                    for (String[] pair : rows) {
                        String k = pair.length > 0 ? pair[0] : "";
                        String v = pair.length > 1 ? pair[1] : "";
                        writeRow(bw, new String[]{k, v});
                    }
                    return rows.size();
                }
            }

            @Override
            protected void done() {
                showExportResult(parent, target, this, "metrik");
            }
        };
        worker.execute();
    }

    private static List<String[]> extractLaporanItems(String json) {
        List<String[]> list = new java.util.ArrayList<>();
        Matcher itemMatcher = Pattern.compile("\\{[^\\{\\}]*\"id_transaksi\"[^\\{\\}]*\\}").matcher(json);
        while (itemMatcher.find()) {
            String obj = itemMatcher.group();
            list.add(new String[]{
                    extractJsonValue(obj, "id_transaksi", ""),
                    extractJsonValue(obj, "tanggal_masuk", "-"),
                    extractJsonValue(obj, "pelanggan", ""),
                    extractJsonValue(obj, "status_proses", "Diterima"),
                    extractJsonValue(obj, "status_bayar", "Belum Lunas"),
                    extractJsonValue(obj, "dibayar", "0"),
                    extractJsonValue(obj, "total_biaya", "0"),
                    extractJsonValue(obj, "waktu_pembayaran", "-"),
                    extractJsonValue(obj, "waktu_pengambilan", "-")
            });
        }
        return list;
    }

    private static String extractJsonValue(String json, String key, String def) {
        if (Pattern.compile("\"" + key + "\"\\s*:\\s*null").matcher(json).find()) {
            return def;
        }
        Matcher strM = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        if (strM.find()) return strM.group(1);
        Matcher numM = Pattern.compile("\"" + key + "\"\\s*:\\s*([0-9]+)").matcher(json);
        return numM.find() ? numM.group(1) : def;
    }

    private static File chooseCsvFile(Component parent, String baseName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Report CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        chooser.setSelectedFile(new File(baseName + "_" + LocalDateTime.now().format(TS_FMT) + ".csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        return ensureExtension(chooser.getSelectedFile(), ".csv");
    }

    private static BufferedWriter newWriter(File target) throws Exception {
        BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8));
        bw.write('\uFEFF');
        return bw;
    }

    private static void writeHeaderBlock(BufferedWriter bw, List<String> lines) throws Exception {
        if (lines == null || lines.isEmpty()) return;
        for (String line : lines) {
            writeRow(bw, new String[]{line});
        }
        bw.newLine();
    }

    private static void writeRow(BufferedWriter bw, String[] cols) throws Exception {
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) bw.write(';');
            bw.write(escapeCsv(cols[i] == null ? "" : cols[i], ';'));
        }
        bw.newLine();
    }

    private static void showExportResult(
            Component parent,
            File target,
            SwingWorker<Integer, Void> worker,
            String unitLabel
    ) {
        try {
            int count = worker.get();
            JOptionPane.showMessageDialog(
                    parent,
                    "Report berhasil disimpan (" + count + " " + unitLabel + ") ke:\n" + target.getAbsolutePath(),
                    "Export Berhasil",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ex) {
            String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
            JOptionPane.showMessageDialog(parent, "Gagal mengekspor report: " + msg, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static File ensureExtension(File f, String ext) {
        String name = f.getName().toLowerCase();
        if (name.endsWith(ext)) return f;
        return new File(f.getParentFile(), f.getName() + ext);
    }

    private static String escapeCsv(String val, char sep) {
        boolean needQuote = val.indexOf(sep) >= 0 || val.indexOf('"') >= 0 || val.indexOf('\n') >= 0 || val.indexOf('\r') >= 0;
        String escaped = val.replace("\"", "\"\"");
        return needQuote ? "\"" + escaped + "\"" : escaped;
    }

    public static void drawWatermark(Graphics2D g2, String text, int x, int y) {
        g2.drawString(text, x, y);
    }
}