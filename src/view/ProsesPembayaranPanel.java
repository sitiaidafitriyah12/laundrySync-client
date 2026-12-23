package view;

import java.awt.*;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.TransaksiLaundry;
import util.ReportExporter;

public class ProsesPembayaranPanel extends JPanel {
    private final JButton btnUpdateStatus;
    private final JButton btnProsesPembayaran;
    private final JButton btnAmbilLaundry;
    private final JButton btnRefresh;
    private final JButton btnExportCsv;
    private final JTextField txtCari;
    private final JTable table;
    private final DefaultTableModel model;

    public ProsesPembayaranPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 16, 26));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setBackground(Color.WHITE);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setBackground(Color.WHITE);

        JLabel lblJudul = new JLabel("Manajemen Proses & Pembayaran");
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblJudul.setForeground(new Color(18, 42, 74));

        JLabel lblSub = new JLabel("Kelola status pengerjaan laundry, pembayaran pelanggan, dan pengambilan transaksi.");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblSub.setForeground(new Color(90, 100, 115));
        lblSub.setBorder(BorderFactory.createEmptyBorder(6, 0, 12, 0));

        titleBox.add(lblJudul);
        titleBox.add(lblSub);

        JLabel lblAdmin = new JLabel("Administrator");
        lblAdmin.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblAdmin.setForeground(new Color(25, 35, 50));

        topHeader.add(titleBox, BorderLayout.WEST);
        topHeader.add(lblAdmin, BorderLayout.EAST);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonRow.setBackground(Color.WHITE);
        buttonRow.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));

        btnUpdateStatus = makeBtn("Update Status", new Color(25, 118, 210), 130);
        btnProsesPembayaran = makeBtn("Proses Pembayaran", new Color(245, 158, 11), 165);
        btnAmbilLaundry = makeBtn("Ambil Laundry", new Color(56, 142, 60), 135);
        btnRefresh = makeBtn("Refresh", new Color(46, 150, 90), 125);
        btnExportCsv = makeBtn("Export CSV", new Color(75, 85, 99), 125);

        buttonRow.add(btnUpdateStatus);
        buttonRow.add(btnProsesPembayaran);
        buttonRow.add(btnAmbilLaundry);
        buttonRow.add(btnRefresh);
        buttonRow.add(btnExportCsv);

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchRow.setBackground(Color.WHITE);
        searchRow.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JLabel lblCari = new JLabel("Cari Transaksi:   ");
        lblCari.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblCari.setForeground(new Color(30, 40, 55));

        txtCari = new JTextField();
        txtCari.setPreferredSize(new Dimension(210, 26));
        txtCari.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtCari.setBorder(BorderFactory.createLineBorder(new Color(165, 175, 190)));

        searchRow.add(lblCari);
        searchRow.add(txtCari);

        JPanel northContainer = new JPanel();
        northContainer.setLayout(new BoxLayout(northContainer, BoxLayout.Y_AXIS));
        northContainer.setBackground(Color.WHITE);
        topHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        northContainer.add(topHeader);
        northContainer.add(buttonRow);
        northContainer.add(searchRow);

        String[] cols = {
                "ID Transaksi", "Pelanggan", "Total Biaya", "Status Proses",
                "Status Bayar", "Dibayar", "Waktu Pembayaran", "Waktu Pengambilan"
        };
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        table = new JTable(model);
        table.setRowHeight(28);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.setForeground(new Color(35, 45, 60));
        table.setGridColor(new Color(210, 216, 224));
        table.setShowGrid(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);

        table.getTableHeader().setPreferredSize(new Dimension(0, 32));
        table.getTableHeader().setBackground(new Color(12, 34, 62));
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        table.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    setBackground(Color.WHITE);
                    setForeground(new Color(35, 45, 60));
                }
                return c;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(185, 193, 204)));

        JLabel lblFooter = new JLabel("Manajemen Proses Laundry dan Pembayaran");
        lblFooter.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblFooter.setForeground(new Color(110, 120, 135));
        lblFooter.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        add(northContainer, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(lblFooter, BorderLayout.SOUTH);

        btnExportCsv.addActionListener(e -> ReportExporter.exportTableToCsvAsync(
                this,
                table,
                "daftar_transaksi_pembayaran",
                List.of("Filter pencarian: " + getCariText())
        ));
    }

    private JButton makeBtn(String text, Color bg, int width) {
        JButton b = new JButton(text);
        b.setPreferredSize(new Dimension(width, 34));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    public void setRows(List<TransaksiLaundry> list) {
        model.setRowCount(0);
        for (TransaksiLaundry t : list) {
            model.addRow(new Object[]{
                    t.getIdTransaksi(),
                    t.getPelanggan(),
                    formatRp(t.getTotalBiaya()),
                    t.getStatusProses(),
                    t.getStatusBayar(),
                    formatRp(t.getDibayar()),
                    t.getWaktuPembayaran(),
                    t.getWaktuPengambilan()
            });
        }
    }

    private String formatRp(long val) {
        NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("id", "ID"));
        return "Rp" + nf.format(val);
    }

    public String getSelectedId() {
        int r = table.getSelectedRow();
        return r < 0 ? null : String.valueOf(model.getValueAt(r, 0));
    }

    public String getSelectedStatusProses() {
        int r = table.getSelectedRow();
        return r < 0 ? null : String.valueOf(model.getValueAt(r, 3));
    }

    public String getSelectedStatusBayar() {
        int r = table.getSelectedRow();
        return r < 0 ? null : String.valueOf(model.getValueAt(r, 4));
    }

    public long getSelectedTotalBiaya() {
        int r = table.getSelectedRow();
        if (r < 0) return 0;
        String digits = String.valueOf(model.getValueAt(r, 2)).replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Long.parseLong(digits);
    }

    public String getCariText() {
        return txtCari.getText().trim();
    }

    public JTable getTable() { return table; }
    public JButton getBtnUpdateStatus() { return btnUpdateStatus; }
    public JButton getBtnProsesPembayaran() { return btnProsesPembayaran; }
    public JButton getBtnAmbilLaundry() { return btnAmbilLaundry; }
    public JButton getBtnRefresh() { return btnRefresh; }
    public JButton getBtnExportCsv() { return btnExportCsv; }
    public JTextField getTxtCari() { return txtCari; }
}