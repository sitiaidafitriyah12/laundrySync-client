package view;

import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import util.ReportExporter;

public class MonitoringLaporanPanel extends JPanel {
    private static final Color BG_PAGE = new Color(244, 247, 250);
    private static final Color NAVY = new Color(20, 40, 75);
    private static final Color BLUE = new Color(33, 107, 224);
    private static final Color GREEN = new Color(27, 154, 89);
    private static final Color AMBER = new Color(228, 155, 15);
    private static final Color PURPLE = new Color(126, 74, 198);
    private static final Color TEXT_MUTED = new Color(120, 134, 153);
    private static final Color BORDER_LIGHT = new Color(225, 231, 238);

    private final JLabel lblTanggal = new JLabel();
    private final JLabel lblUpdated = new JLabel("Diperbarui --:--:--");
    private final JLabel lblNotif = new JLabel("Real-time: Terhubung ke WebSocket server");
    private final JButton btnRefreshMonitoring = new JButton("Refresh");

    private final JLabel lblTotalTransaksi = new JLabel("0");
    private final JLabel lblSedangDiproses = new JLabel("0");
    private final JLabel lblJumlahLunas = new JLabel("0");
    private final JLabel lblTotalPendapatan = new JLabel("Rp 0");

    private final StatusBarChartPanel chartPanel = new StatusBarChartPanel();
    private final CompositionBarPanel compPanel = new CompositionBarPanel();
    private final JLabel lblCompLunas = new JLabel("Lunas: 0 (0%)");
    private final JLabel lblCompBelum = new JLabel("Belum Lunas: 0 (0%)");
    private final JButton btnPintasanProses = new JButton("Proses & Pembayaran");
    private final JButton btnMuatLaporan = new JButton("Muat Laporan");
    private final JButton btnExportLaporanCsv = new JButton("Export CSV");
    private final JButton btnCetakLaporanPdf = new JButton("Cetak / PDF");
    private final JButton btnExportProsesCsv = new JButton("Export Proses CSV");
    private final JButton btnExportRingkasanCsv = new JButton("Export KPI CSV");

    private final DefaultTableModel modelProses = new DefaultTableModel(
            new String[]{"ID", "Pelanggan", "Status", "Bayar", "Total", "Tgl Masuk"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblProses = new JTable(modelProses);

    private final JTextField txtDari = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 9);
    private final JTextField txtSampai = new JTextField(LocalDate.now().toString(), 9);
    private final JLabel lblRekapLaporan = new JLabel("Rekap: 0 transaksi | Pendapatan: Rp 0");
    private final DefaultTableModel modelLaporan = new DefaultTableModel(
            new String[]{"ID", "Tanggal", "Pelanggan", "Status", "Bayar", "Dibayar", "Total"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblLaporan = new JTable(modelLaporan);

    private int curTotal = 0, curProses = 0, curLunas = 0, curBelum = 0;
    private long curPendapatan = 0;

    public MonitoringLaporanPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(BG_PAGE);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel greetPanel = new JPanel();
        greetPanel.setLayout(new BoxLayout(greetPanel, BoxLayout.Y_AXIS));
        greetPanel.setOpaque(false);

        JLabel lblGreet = new JLabel("Selamat datang, Administrator!");
        lblGreet.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblGreet.setForeground(NAVY);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.forLanguageTag("id-ID"));
        lblTanggal.setText(LocalDate.now().format(fmt));
        lblTanggal.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblTanggal.setForeground(TEXT_MUTED);

        lblNotif.setFont(new Font("SansSerif", Font.ITALIC, 11));
        lblNotif.setForeground(BLUE);

        greetPanel.add(lblGreet);
        greetPanel.add(Box.createRigidArea(new Dimension(0, 2)));
        greetPanel.add(lblTanggal);
        greetPanel.add(Box.createRigidArea(new Dimension(0, 2)));
        greetPanel.add(lblNotif);

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        rightHeader.setOpaque(false);
        lblUpdated.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblUpdated.setForeground(TEXT_MUTED);
        styleFlatButton(btnRefreshMonitoring, GREEN, Color.WHITE, 96, 36);
        rightHeader.add(lblUpdated);
        rightHeader.add(btnRefreshMonitoring);

        header.add(greetPanel, BorderLayout.WEST);
        header.add(rightHeader, BorderLayout.EAST);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JPanel cardsRow = new JPanel(new GridLayout(1, 4, 14, 0));
        cardsRow.setOpaque(false);
        cardsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        cardsRow.add(buatKartu("Total Transaksi", lblTotalTransaksi, "transaksi tercatat", BLUE));
        cardsRow.add(buatKartu("Sedang Diproses", lblSedangDiproses, "perlu tindak lanjut", GREEN));
        cardsRow.add(buatKartu("Transaksi Lunas", lblJumlahLunas, "pembayaran selesai", AMBER));
        cardsRow.add(buatKartu("Total Pendapatan", lblTotalPendapatan, "akumulasi lunas", PURPLE));
        body.add(cardsRow);
        body.add(Box.createRigidArea(new Dimension(0, 14)));

        JPanel midRow = new JPanel(new GridLayout(1, 2, 14, 0));
        midRow.setOpaque(false);
        midRow.setPreferredSize(new Dimension(0, 175));
        midRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 185));

        JPanel chartCard = buatCardContainer("Transaksi (6 Periode / Status)");
        chartCard.add(chartPanel, BorderLayout.CENTER);

        JPanel compCard = buatCardContainer("Komposisi Pembayaran & Pintasan");
        JPanel compInner = new JPanel();
        compInner.setLayout(new BoxLayout(compInner, BoxLayout.Y_AXIS));
        compInner.setOpaque(false);
        compInner.setBorder(BorderFactory.createEmptyBorder(14, 4, 4, 4));

        compPanel.setPreferredSize(new Dimension(0, 28));
        compPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        compInner.add(compPanel);
        compInner.add(Box.createRigidArea(new Dimension(0, 14)));

        JPanel legendRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        legendRow.setOpaque(false);
        legendRow.add(buatLegendItem(NAVY, lblCompLunas));
        legendRow.add(buatLegendItem(PURPLE, lblCompBelum));
        compInner.add(legendRow);
        compInner.add(Box.createRigidArea(new Dimension(0, 18)));

        JPanel shortcutRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        shortcutRow.setOpaque(false);
        styleFlatButton(btnPintasanProses, BLUE, Color.WHITE, 165, 36);
        styleFlatButton(btnMuatLaporan, GREEN, Color.WHITE, 135, 36);
        styleFlatButton(btnExportRingkasanCsv, NAVY, Color.WHITE, 135, 36);
        shortcutRow.add(btnPintasanProses);
        shortcutRow.add(btnMuatLaporan);
        shortcutRow.add(btnExportRingkasanCsv);
        compInner.add(shortcutRow);

        compCard.add(compInner, BorderLayout.CENTER);
        midRow.add(chartCard);
        midRow.add(compCard);
        body.add(midRow);
        body.add(Box.createRigidArea(new Dimension(0, 14)));

        JPanel tableRow = new JPanel(new GridLayout(1, 2, 14, 0));
        tableRow.setOpaque(false);

        JPanel prosesCard = buatCardContainer("Transaksi Sedang Diproses (Real-Time)");
        JPanel prosesActionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        prosesActionBar.setOpaque(false);
        styleFlatButton(btnExportProsesCsv, PURPLE, Color.WHITE, 155, 28);
        prosesActionBar.add(btnExportProsesCsv);
        styleNavyTable(tblProses);
        JPanel prosesBody = new JPanel(new BorderLayout(0, 6));
        prosesBody.setOpaque(false);
        prosesBody.add(prosesActionBar, BorderLayout.NORTH);
        prosesBody.add(new JScrollPane(tblProses), BorderLayout.CENTER);
        prosesCard.add(prosesBody, BorderLayout.CENTER);

        JPanel laporanCard = buatCardContainer("Laporan Transaksi Per Periode");
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Dari:"));
        filterBar.add(txtDari);
        filterBar.add(new JLabel("Sampai:"));
        filterBar.add(txtSampai);
        styleFlatButton(btnExportLaporanCsv, BLUE, Color.WHITE, 100, 28);
        styleFlatButton(btnCetakLaporanPdf, NAVY, Color.WHITE, 100, 28);
        filterBar.add(btnExportLaporanCsv);
        filterBar.add(btnCetakLaporanPdf);

        lblRekapLaporan.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblRekapLaporan.setForeground(NAVY);

        JPanel laporanTop = new JPanel(new BorderLayout(4, 2));
        laporanTop.setOpaque(false);
        laporanTop.add(filterBar, BorderLayout.NORTH);
        laporanTop.add(lblRekapLaporan, BorderLayout.SOUTH);

        styleNavyTable(tblLaporan);
        JPanel laporanBody = new JPanel(new BorderLayout(0, 6));
        laporanBody.setOpaque(false);
        laporanBody.add(laporanTop, BorderLayout.NORTH);
        laporanBody.add(new JScrollPane(tblLaporan), BorderLayout.CENTER);
        laporanCard.add(laporanBody, BorderLayout.CENTER);

        tableRow.add(prosesCard);
        tableRow.add(laporanCard);
        body.add(tableRow);

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        btnExportLaporanCsv.addActionListener(e -> ReportExporter.exportTableToCsvAsync(
                this,
                tblLaporan,
                "laporan_transaksi_" + txtDari.getText() + "_sd_" + txtSampai.getText(),
                List.of(lblRekapLaporan.getText())
        ));

        btnCetakLaporanPdf.addActionListener(e -> ReportExporter.printTableReport(
                this,
                tblLaporan,
                "LaundrySync - Laporan Transaksi (" + txtDari.getText() + " s/d " + txtSampai.getText() + ")",
                lblRekapLaporan.getText()
        ));

        btnExportProsesCsv.addActionListener(e -> ReportExporter.exportTableToCsvAsync(
                this,
                tblProses,
                "transaksi_sedang_diproses",
                List.of(
                        "Total: " + curTotal,
                        "Proses: " + curProses,
                        "Lunas: " + curLunas,
                        "Belum Lunas: " + curBelum
                )
        ));

        btnExportRingkasanCsv.addActionListener(e -> ReportExporter.exportRingkasanCsv(
                this,
                List.of(
                        new String[]{"Total Transaksi", String.valueOf(curTotal)},
                        new String[]{"Sedang Diproses", String.valueOf(curProses)},
                        new String[]{"Transaksi Lunas", String.valueOf(curLunas)},
                        new String[]{"Belum Lunas", String.valueOf(curBelum)},
                        new String[]{"Total Pendapatan", String.valueOf(curPendapatan)}
                ),
                "ringkasan_dashboard_laundrysync"
        ));
    }

    private JPanel buatKartu(String judul, JLabel nilaiLabel, String subjudul, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 1, 1, BORDER_LIGHT),
                        BorderFactory.createEmptyBorder(14, 16, 14, 14)
                )
        ));

        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblJudul.setForeground(new Color(100, 116, 139));

        nilaiLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        nilaiLabel.setForeground(NAVY);

        JLabel lblSub = new JLabel(subjudul);
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblSub.setForeground(TEXT_MUTED);

        card.add(lblJudul, BorderLayout.NORTH);
        card.add(nilaiLabel, BorderLayout.CENTER);
        card.add(lblSub, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buatCardContainer(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(NAVY);
        card.add(lbl, BorderLayout.NORTH);
        return card;
    }

    private JPanel buatLegendItem(Color color, JLabel textLabel) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        JPanel box = new JPanel();
        box.setPreferredSize(new Dimension(11, 11));
        box.setBackground(color);
        textLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        textLabel.setForeground(NAVY);
        p.add(box);
        p.add(textLabel);
        return p;
    }

    private void styleFlatButton(JButton btn, Color bg, Color fg, int w, int h) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setPreferredSize(new Dimension(w, h));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void styleNavyTable(JTable table) {
        table.setRowHeight(26);
        table.setGridColor(BORDER_LIGHT);
        table.setShowVerticalLines(false);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setForeground(NAVY);
        table.setSelectionBackground(new Color(227, 242, 253));
        table.setSelectionForeground(NAVY);

        JTableHeader th = table.getTableHeader();
        th.setBackground(NAVY);
        th.setForeground(Color.WHITE);
        th.setFont(new Font("SansSerif", Font.BOLD, 12));
        th.setPreferredSize(new Dimension(0, 32));
        th.setReorderingAllowed(false);

        DefaultTableCellRenderer cellPad = new DefaultTableCellRenderer();
        cellPad.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        table.setDefaultRenderer(Object.class, cellPad);
    }

    public void setNotifikasi(String teks) {
        lblNotif.setText("Real-time: " + teks);
    }

    public void setRingkasan(int total, int proses, int lunas, long pendapatan) {
        this.curTotal = total;
        this.curProses = proses;
        this.curLunas = lunas;
        this.curBelum = Math.max(0, total - lunas);
        this.curPendapatan = pendapatan;

        lblTotalTransaksi.setText(String.valueOf(total));
        lblSedangDiproses.setText(String.valueOf(proses));
        lblJumlahLunas.setText(String.valueOf(lunas));
        lblTotalPendapatan.setText("Rp " + String.format("%,d", pendapatan).replace(',', '.'));
        lblUpdated.setText("Diperbarui " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));

        int pctLunas = total > 0 ? Math.round((lunas * 100f) / total) : 0;
        int pctBelum = total > 0 ? 100 - pctLunas : 0;
        lblCompLunas.setText("Lunas: " + lunas + " (" + pctLunas + "%)");
        lblCompBelum.setText("Belum Lunas: " + curBelum + " (" + pctBelum + "%)");

        chartPanel.setValues(total, proses, lunas, curBelum);
        compPanel.setValues(lunas, curBelum);
    }

    public void setRekapLaporan(int jumlah, long tagihan, long pendapatan) {
        lblRekapLaporan.setText(String.format(
                "Rekap: %d transaksi | Tagihan: Rp %,d | Pendapatan: Rp %,d",
                jumlah, tagihan, pendapatan
        ).replace(',', '.'));
    }

    public DefaultTableModel getModelProses() { return modelProses; }
    public DefaultTableModel getModelLaporan() { return modelLaporan; }
    public JTable getTblProses() { return tblProses; }
    public JTable getTblLaporan() { return tblLaporan; }
    public String getRekapLaporanText() { return lblRekapLaporan.getText(); }
    public JTextField getTxtDari() { return txtDari; }
    public JTextField getTxtSampai() { return txtSampai; }
    public JButton getBtnMuatLaporan() { return btnMuatLaporan; }
    public JButton getBtnExportLaporanCsv() { return btnExportLaporanCsv; }
    public JButton getBtnCetakLaporanPdf() { return btnCetakLaporanPdf; }
    public JButton getBtnExportProsesCsv() { return btnExportProsesCsv; }
    public JButton getBtnExportRingkasanCsv() { return btnExportRingkasanCsv; }
    public JButton getBtnRefreshMonitoring() { return btnRefreshMonitoring; }
    public JButton getBtnPintasanProses() { return btnPintasanProses; }

    private static class StatusBarChartPanel extends JPanel {
        private int[] values = {0, 0, 0, 0};
        private final String[] labels = {"Total", "Proses", "Lunas", "Belum"};

        StatusBarChartPanel() {
            setOpaque(false);
        }

        void setValues(int total, int proses, int lunas, int belum) {
            this.values = new int[]{total, proses, lunas, belum};
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int bottomPad = 26;
            int topPad = 24;
            int maxBarH = Math.max(20, h - bottomPad - topPad);
            int maxVal = 1;
            for (int v : values) maxVal = Math.max(maxVal, v);

            int slotW = w / values.length;
            int barW = Math.min(54, slotW - 24);

            for (int i = 0; i < values.length; i++) {
                int barH = Math.max(4, (int) ((values[i] / (double) maxVal) * maxBarH));
                int x = i * slotW + (slotW - barW) / 2;
                int y = h - bottomPad - barH;

                g2.setColor(BLUE);
                g2.fillRoundRect(x, y, barW, barH, 8, 8);

                g2.setColor(NAVY);
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                String vStr = String.valueOf(values[i]);
                int vw = g2.getFontMetrics().stringWidth(vStr);
                g2.drawString(vStr, x + (barW - vw) / 2, y - 6);

                g2.setColor(TEXT_MUTED);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                int lw = g2.getFontMetrics().stringWidth(labels[i]);
                g2.drawString(labels[i], x + (barW - lw) / 2, h - 8);
            }
            g2.dispose();
        }
    }

    private static class CompositionBarPanel extends JPanel {
        private int leftVal = 1;
        private int rightVal = 0;

        CompositionBarPanel() {
            setOpaque(false);
        }

        void setValues(int left, int right) {
            this.leftVal = Math.max(0, left);
            this.rightVal = Math.max(0, right);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int total = leftVal + rightVal;
            if (total == 0) {
                g2.setColor(BORDER_LIGHT);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
                g2.dispose();
                return;
            }

            int leftW = (int) Math.round((leftVal / (double) total) * w);
            g2.setColor(NAVY);
            g2.fillRoundRect(0, 0, w, h, 12, 12);

            if (rightVal > 0) {
                g2.setColor(PURPLE);
                g2.fillRect(leftW, 0, Math.max(0, w - leftW - 6), h);
                g2.fillRoundRect(Math.max(0, w - 12), 0, 12, h, 12, 12);
            }
            g2.dispose();
        }
    }
}