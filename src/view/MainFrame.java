package view;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;

public class MainFrame extends JFrame {
    private static final String CARD_DASHBOARD = "DASHBOARD";
    private static final String CARD_PROSES = "PROSES";

    private static final Color NAVY = new Color(20, 40, 75);
    private static final Color NAV_BTN_BLUE = new Color(33, 107, 224);
    private static final Color BORDER_LIGHT = new Color(225, 231, 238);

    private final ProsesPembayaranPanel prosesPanel;
    private final MonitoringLaporanPanel monitoringPanel;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> menuButtons = new LinkedHashMap<>();
    private final JLabel lblTopTitle = new JLabel("Dashboard");

    public MainFrame() {
        setTitle("LaundrySync - Sistem Manajemen Laundry");
        setSize(1340, 780);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // TOPBAR ATAS (membentang penuh)
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setBackground(Color.WHITE);
        topbar.setPreferredSize(new Dimension(0, 56));
        topbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_LIGHT),
                BorderFactory.createEmptyBorder(0, 22, 0, 24)
        ));

        lblTopTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblTopTitle.setForeground(NAVY);

        JLabel lblUserInfo = new JLabel("<html><b>Administrator</b>  <font color='#8A99AD'>|</font>  <b>ADMIN</b></html>");
        lblUserInfo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblUserInfo.setForeground(NAVY);

        topbar.add(lblTopTitle, BorderLayout.WEST);
        topbar.add(lblUserInfo, BorderLayout.EAST);

        // BODY BAWAH (Sidebar kiri + CardLayout kanan)
        JPanel bodyWrapper = new JPanel(new BorderLayout());

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(245, 0));

        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBackground(NAVY);
        navList.setBorder(BorderFactory.createEmptyBorder(18, 18, 16, 18));

        JLabel lblBrand = new JLabel("LaundrySync");
        lblBrand.setFont(new Font("SansSerif", Font.BOLD, 25));
        lblBrand.setForeground(Color.WHITE);
        lblBrand.setAlignmentX(Component.RIGHT_ALIGNMENT);

        JLabel lblSub = new JLabel("MANAGEMENT SYSTEM");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 10));
        lblSub.setForeground(new Color(165, 182, 206));
        lblSub.setBorder(BorderFactory.createEmptyBorder(2, 0, 24, 0));
        lblSub.setAlignmentX(Component.RIGHT_ALIGNMENT);

        navList.add(lblBrand);
        navList.add(lblSub);

        String[] menus = {"Dashboard", "Proses & Pembayaran", "Manajemen Layanan", "Manajemen Transaksi"};
        for (String m : menus) {
            JButton item = new JButton(m);
            item.setMaximumSize(new Dimension(209, 40));
            item.setPreferredSize(new Dimension(209, 40));
            item.setFont(new Font("SansSerif", Font.BOLD, 13));
            item.setAlignmentX(Component.CENTER_ALIGNMENT);
            item.setHorizontalAlignment(SwingConstants.CENTER);
            item.setFocusPainted(false);
            item.setBorderPainted(false);
            item.setOpaque(true);
            item.setCursor(new Cursor(Cursor.HAND_CURSOR));

            item.addActionListener(e -> {
                if ("Dashboard".equals(m)) {
                    showCard(CARD_DASHBOARD, m);
                } else if ("Proses & Pembayaran".equals(m)) {
                    showCard(CARD_PROSES, m);
                } else {
                    JOptionPane.showMessageDialog(
                            this,
                            m + " dikelola oleh modul rekan tim.",
                            "Info Modul",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                }
            });

            menuButtons.put(m, item);
            navList.add(item);
            navList.add(Box.createRigidArea(new Dimension(0, 12)));
        }

        sidebar.add(navList, BorderLayout.NORTH);

        monitoringPanel = new MonitoringLaporanPanel();
        prosesPanel = new ProsesPembayaranPanel();

        monitoringPanel.getBtnPintasanProses().addActionListener(e -> showCard(CARD_PROSES, "Proses & Pembayaran"));

        contentPanel.add(monitoringPanel, CARD_DASHBOARD);
        contentPanel.add(prosesPanel, CARD_PROSES);

        bodyWrapper.add(sidebar, BorderLayout.WEST);
        bodyWrapper.add(contentPanel, BorderLayout.CENTER);

        add(topbar, BorderLayout.NORTH);
        add(bodyWrapper, BorderLayout.CENTER);

        showCard(CARD_DASHBOARD, "Dashboard");
    }

    private void showCard(String cardName, String activeMenu) {
        cardLayout.show(contentPanel, cardName);
        lblTopTitle.setText(activeMenu);

        for (Map.Entry<String, JButton> entry : menuButtons.entrySet()) {
            JButton btn = entry.getValue();
            boolean isActive = entry.getKey().equals(activeMenu);
            btn.setBackground(isActive ? NAV_BTN_BLUE : new Color(36, 63, 108));
            btn.setForeground(Color.WHITE);
        }
    }

    public ProsesPembayaranPanel getProsesPanel() {
        return prosesPanel;
    }

    public MonitoringLaporanPanel getMonitoringPanel() {
        return monitoringPanel;
    }
}