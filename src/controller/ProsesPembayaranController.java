package controller;

import api.LaundryApiClient;
import api.LaundryWsClient;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import util.ReportExporter;
import view.MainFrame;
import view.MonitoringLaporanPanel;
import view.ProsesPembayaranPanel;
import worker.AmbilLaundryWorker;
import worker.LoadLaporanWorker;
import worker.LoadMonitoringWorker;
import worker.LoadTransaksiWorker;
import worker.ProsesPembayaranWorker;
import worker.UpdateStatusWorker;

public class ProsesPembayaranController {
    private final MainFrame frame;
    private final ProsesPembayaranPanel panel;
    private final MonitoringLaporanPanel monitoringPanel;
    private final LaundryApiClient api;
    private final LaundryWsClient ws;

    public ProsesPembayaranController(MainFrame frame, String apiBaseUrl, String wsHost, int wsPort) {
        this.frame = frame;
        this.panel = frame.getProsesPanel();
        this.monitoringPanel = frame.getMonitoringPanel();
        this.api = new LaundryApiClient(apiBaseUrl);
        this.ws = new LaundryWsClient(wsHost, wsPort, this::handleWsMessage);

        bindEvents();
        this.ws.start();
        muatData();
        muatMonitoring();
        muatLaporan();
    }

    private void handleWsMessage(String rawJson) {
        String event = extractString(rawJson, "event");
        String message = extractString(rawJson, "message");

        String teksNotif;
        if ("TRANSAKSI_BARU".equalsIgnoreCase(event)) {
            teksNotif = message.isEmpty() ? "Transaksi baru dibuat — data diperbarui." : message;
        } else if (!event.isEmpty()) {
            teksNotif = message.isEmpty() ? ("Event " + event + " diterima.") : message;
        } else {
            teksNotif = "Perubahan data diterima dari server.";
        }

        SwingUtilities.invokeLater(() -> {
            monitoringPanel.setNotifikasi(teksNotif);
            muatData();
            muatMonitoring();
        });
    }

    private void bindEvents() {
        panel.getBtnRefresh().addActionListener(e -> {
            muatData();
            muatMonitoring();
        });
        panel.getTxtCari().addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                muatData();
            }
        });
        panel.getBtnUpdateStatus().addActionListener(e -> aksiUpdateStatus());
        panel.getBtnProsesPembayaran().addActionListener(e -> aksiBayar());
        panel.getBtnAmbilLaundry().addActionListener(e -> aksiAmbil());

        monitoringPanel.getBtnRefreshMonitoring().addActionListener(e -> muatMonitoring());
        monitoringPanel.getBtnMuatLaporan().addActionListener(e -> muatLaporan());

        replaceActionListeners(panel.getBtnExportCsv(), e -> ReportExporter.exportAllTransaksiFromApiAsync(
                frame,
                api,
                "semua_transaksi_laundrysync",
                List.of("Laporan Transaksi & Pembayaran (Data Penuh API)")
        ));

        replaceActionListeners(monitoringPanel.getBtnExportLaporanCsv(), e -> ReportExporter.exportLaporanPeriodeFromApiAsync(
                frame,
                api,
                monitoringPanel.getTxtDari().getText().trim(),
                monitoringPanel.getTxtSampai().getText().trim(),
                "laporan_periode_lengkap"
        ));

        replaceActionListeners(monitoringPanel.getBtnCetakLaporanPdf(), e -> ReportExporter.printAllTransaksiFromApi(
                frame,
                api,
                "LaundrySync - Laporan Transaksi Lengkap",
                monitoringPanel.getRekapLaporanText()
        ));
    }

    private void replaceActionListeners(JButton button, ActionListener listener) {
        if (button == null) return;
        for (ActionListener al : button.getActionListeners()) {
            button.removeActionListener(al);
        }
        button.addActionListener(listener);
    }

    public void muatData() {
        new LoadTransaksiWorker(
                api,
                panel.getCariText(),
                panel::setRows,
                err -> JOptionPane.showMessageDialog(frame, "Gagal memuat data: " + err, "Error", JOptionPane.ERROR_MESSAGE)
        ).execute();
    }

    public void muatMonitoring() {
        new LoadMonitoringWorker(
                api,
                this::renderMonitoring,
                ex -> monitoringPanel.setNotifikasi("Gagal memuat monitoring: " + ex.getMessage())
        ).execute();
    }

    public void muatLaporan() {
        String dari = monitoringPanel.getTxtDari().getText().trim();
        String sampai = monitoringPanel.getTxtSampai().getText().trim();

        if (!dari.matches("\\d{4}-\\d{2}-\\d{2}") || !sampai.matches("\\d{4}-\\d{2}-\\d{2}")) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Format tanggal harus YYYY-MM-DD.",
                    "Validasi Laporan",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (dari.compareTo(sampai) > 0) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Tanggal Dari tidak boleh lebih besar dari Sampai.",
                    "Validasi Laporan",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        new LoadLaporanWorker(
                api,
                dari,
                sampai,
                this::renderLaporan,
                ex -> JOptionPane.showMessageDialog(
                        frame,
                        ex.getMessage(),
                        "Validasi Laporan",
                        JOptionPane.WARNING_MESSAGE
                )
        ).execute();
    }

    private void renderMonitoring(String json) {
        String ringkasanBlock = extractObjectBlock(json, "ringkasan");
        int total = (int) extractLong(ringkasanBlock, "total_transaksi");
        int proses = (int) extractLong(ringkasanBlock, "sedang_diproses");
        int lunas = (int) extractLong(ringkasanBlock, "jumlah_lunas");
        long pendapatan = extractLong(ringkasanBlock, "total_pendapatan");

        monitoringPanel.setRingkasan(total, proses, lunas, pendapatan);

        DefaultTableModel model = monitoringPanel.getModelProses();
        model.setRowCount(0);

        String arrayBlock = extractArrayBlock(json, "sedang_diproses");
        for (String obj : splitJsonObjects(arrayBlock)) {
            model.addRow(new Object[]{
                    extractString(obj, "id_transaksi"),
                    extractString(obj, "pelanggan"),
                    extractString(obj, "status_proses"),
                    extractString(obj, "status_bayar"),
                    formatRupiah(extractLong(obj, "total_biaya")),
                    extractString(obj, "tanggal_masuk")
            });
        }
    }

    private void renderLaporan(String json) {
        String rekapBlock = extractObjectBlock(json, "rekap");
        int jumlah = (int) extractLong(rekapBlock, "jumlah_transaksi");
        long tagihan = extractLong(rekapBlock, "total_tagihan");
        long pendapatan = extractLong(rekapBlock, "total_pendapatan");

        monitoringPanel.setRekapLaporan(jumlah, tagihan, pendapatan);

        DefaultTableModel model = monitoringPanel.getModelLaporan();
        model.setRowCount(0);

        String arrayBlock = extractArrayBlock(json, "transaksi");
        for (String obj : splitJsonObjects(arrayBlock)) {
            model.addRow(new Object[]{
                    extractString(obj, "id_transaksi"),
                    extractString(obj, "tanggal_masuk"),
                    extractString(obj, "pelanggan"),
                    extractString(obj, "status_proses"),
                    extractString(obj, "status_bayar"),
                    formatRupiah(extractLong(obj, "dibayar")),
                    formatRupiah(extractLong(obj, "total_biaya"))
            });
        }
    }

    private void aksiUpdateStatus() {
        String id = panel.getSelectedId();
        if (id == null) {
            JOptionPane.showMessageDialog(frame, "Pilih transaksi terlebih dahulu.");
            return;
        }

        String[] pilihan = {"Diterima", "Dicuci", "Dikeringkan", "Disetrika", "Selesai", "Diambil"};
        String statusBaru = (String) JOptionPane.showInputDialog(
                frame,
                "Pilih status pengerjaan untuk " + id + ":",
                "Update Status",
                JOptionPane.QUESTION_MESSAGE,
                null,
                pilihan,
                panel.getSelectedStatusProses()
        );

        if (statusBaru != null) {
            new UpdateStatusWorker(
                    api,
                    id,
                    statusBaru,
                    res -> {
                        JOptionPane.showMessageDialog(frame, "Status pengerjaan berhasil diubah menjadi: " + statusBaru);
                        muatData();
                        muatMonitoring();
                    },
                    err -> JOptionPane.showMessageDialog(frame, err, "Gagal Update Status", JOptionPane.WARNING_MESSAGE)
            ).execute();
        }
    }

    private void aksiBayar() {
        String id = panel.getSelectedId();
        if (id == null) {
            JOptionPane.showMessageDialog(frame, "Pilih transaksi terlebih dahulu.");
            return;
        }
        if ("Lunas".equalsIgnoreCase(panel.getSelectedStatusBayar())) {
            JOptionPane.showMessageDialog(frame, "Transaksi ini sudah Lunas.");
            return;
        }

        long total = panel.getSelectedTotalBiaya();
        String input = JOptionPane.showInputDialog(
                frame,
                "Total Biaya: Rp" + total + "\nMasukkan jumlah pembayaran:",
                "Proses Pembayaran",
                JOptionPane.PLAIN_MESSAGE
        );

        if (input != null && !input.trim().isEmpty()) {
            try {
                long bayar = Long.parseLong(input.trim().replaceAll("[^0-9]", ""));
                new ProsesPembayaranWorker(
                        api,
                        id,
                        bayar,
                        res -> {
                            Matcher m = Pattern.compile("\"kembalian\"\\s*:\\s*([0-9]+)").matcher(res);
                            long kembali = m.find() ? Long.parseLong(m.group(1)) : 0;
                            JOptionPane.showMessageDialog(frame, "Pembayaran berhasil!\nKembalian: Rp" + kembali);
                            muatData();
                            muatMonitoring();
                        },
                        err -> JOptionPane.showMessageDialog(frame, err, "Validasi Pembayaran", JOptionPane.WARNING_MESSAGE)
                ).execute();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Masukkan angka yang valid.");
            }
        }
    }

    private void aksiAmbil() {
        String id = panel.getSelectedId();
        if (id == null) {
            JOptionPane.showMessageDialog(frame, "Pilih transaksi terlebih dahulu.");
            return;
        }

        int konfirmasi = JOptionPane.showConfirmDialog(
                frame,
                "Catat waktu pengambilan laundry untuk transaksi " + id + "?",
                "Ambil Laundry",
                JOptionPane.YES_NO_OPTION
        );

        if (konfirmasi == JOptionPane.YES_OPTION) {
            new AmbilLaundryWorker(
                    api,
                    id,
                    res -> {
                        JOptionPane.showMessageDialog(frame, "Laundry berhasil diambil.");
                        muatData();
                        muatMonitoring();
                    },
                    err -> JOptionPane.showMessageDialog(frame, err, "Validasi Pengambilan", JOptionPane.WARNING_MESSAGE)
            ).execute();
        }
    }

    private String formatRupiah(long nominal) {
        return "Rp " + String.format("%,d", nominal).replace(',', '.');
    }

    private String extractString(String json, String key) {
        if (json == null) return "";
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private long extractLong(String json, String key) {
        if (json == null) return 0L;
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?[0-9]+)").matcher(json);
        return m.find() ? Long.parseLong(m.group(1)) : 0L;
    }

    private String extractObjectBlock(String json, String key) {
        int idx = json.indexOf("\"" + key + "\"");
        if (idx == -1) return "{}";
        int start = json.indexOf('{', idx);
        if (start == -1) return "{}";
        int depth = 0;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return json.substring(start, i + 1);
            }
        }
        return "{}";
    }

    private String extractArrayBlock(String json, String key) {
        int idx = json.indexOf("\"" + key + "\"");
        if (idx == -1) return "[]";
        int start = json.indexOf('[', idx);
        if (start == -1) return "[]";
        int depth = 0;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) return json.substring(start, i + 1);
            }
        }
        return "[]";
    }

    private List<String> splitJsonObjects(String arrayBlock) {
        java.util.List<String> list = new java.util.ArrayList<>();
        int depth = 0;
        int start = -1;
        boolean inString = false;
        for (int i = 0; i < arrayBlock.length(); i++) {
            char c = arrayBlock.charAt(i);
            if (c == '"' && (i == 0 || arrayBlock.charAt(i - 1) != '\\')) {
                inString = !inString;
            }
            if (inString) continue;
            if (c == '{') {
                if (depth == 0) start = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start != -1) {
                    list.add(arrayBlock.substring(start, i + 1));
                    start = -1;
                }
            }
        }
        return list;
    }
}