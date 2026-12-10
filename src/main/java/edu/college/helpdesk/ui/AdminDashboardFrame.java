package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.TicketStatistics;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Enterprise Admin Management Dashboard.
 * Strictly verifies ADMIN authorization and visualizes real-time database ticket metrics,
 * global recent tickets, and administrative placeholder actions.
 */
public class AdminDashboardFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // UI Color Palette matching the system
    private static final Color BG_SIDEBAR = new Color(15, 23, 42);          // Slate 900
    private static final Color BG_SIDEBAR_ACTIVE = new Color(51, 65, 85);   // Slate 700
    private static final Color BG_MAIN = new Color(248, 250, 252);          // Slate 50
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);           // Slate 900
    private static final Color TEXT_MUTED = new Color(100, 116, 139);       // Slate 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240);     // Slate 200

    // Metric card accent colors
    private static final Color COLOR_TOTAL = new Color(59, 130, 246);       // Blue 500
    private static final Color COLOR_OPEN = new Color(245, 158, 11);        // Amber 500
    private static final Color COLOR_IN_PROGRESS = new Color(99, 102, 241); // Indigo 500
    private static final Color COLOR_RESOLVED = new Color(16, 185, 129);    // Emerald 500
    private static final Color COLOR_CLOSED = new Color(100, 116, 139);     // Slate 500

    private final AdminService adminService;

    // Header & Stat labels
    private JLabel welcomeLabel;
    private JLabel lastUpdatedLabel;
    private JLabel lblTotalCount;
    private JLabel lblOpenCount;
    private JLabel lblInProgressCount;
    private JLabel lblResolvedCount;
    private JLabel lblClosedCount;

    // Table Cards (Table, Empty, Error, Loading)
    private CardLayout tableCardLayout;
    private JPanel tableContainerPanel;
    private DefaultTableModel tableModel;
    private JTable ticketsTable;
    private JLabel errorDetailLabel;

    public AdminDashboardFrame() {
        this(new AdminService());
    }

    public AdminDashboardFrame(AdminService adminService) {
        this.adminService = adminService != null ? adminService : new AdminService();

        // Enforce strict ADMIN authorization in UI constructor
        if (!SessionManager.isLoggedIn() || !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(
                    null,
                    "Access Denied: Administrator role is required to access the Admin Management Console.",
                    "Unauthorized Access",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            new LoginFrame().setVisible(true);
            return;
        }

        initUI();
        loadDashboardData();
    }

    private void initUI() {
        setTitle("Admin Management Console - Online Student Helpdesk");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(1180, 740));
        setMinimumSize(new Dimension(980, 640));

        JPanel rootPane = new JPanel(new BorderLayout());
        rootPane.setBackground(BG_MAIN);

        // Sidebar Navigation
        rootPane.add(createSidebarPanel(), BorderLayout.WEST);

        // Main Content Area
        rootPane.add(createMainContentPanel(), BorderLayout.CENTER);

        setContentPane(rootPane);
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Builds the admin navigation sidebar with profile, module navigation, and logout.
     */
    private JPanel createSidebarPanel() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 740));
        sidebar.setBackground(BG_SIDEBAR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(30, 41, 59)));

        // Top brand header
        JPanel brandPanel = new JPanel();
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setOpaque(false);
        brandPanel.setBorder(new EmptyBorder(24, 20, 20, 20));

        JLabel appTitle = new JLabel("Helpdesk Portal");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 19));
        appTitle.setForeground(Color.WHITE);

        JLabel appSubtitle = new JLabel("Admin Management Console");
        appSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        appSubtitle.setForeground(new Color(148, 163, 184)); // Slate 400

        brandPanel.add(appTitle);
        brandPanel.add(Box.createVerticalStrut(4));
        brandPanel.add(appSubtitle);

        // Admin Profile Widget
        JPanel profileBox = new JPanel();
        profileBox.setLayout(new BoxLayout(profileBox, BoxLayout.Y_AXIS));
        profileBox.setOpaque(false);
        profileBox.setBorder(new CompoundBorder(
                new LineBorder(new Color(30, 41, 59), 1, true),
                new EmptyBorder(12, 12, 12, 12)
        ));

        String adminName = SessionManager.getCurrentUserName();
        JLabel profileName = new JLabel(adminName);
        profileName.setFont(new Font("Segoe UI", Font.BOLD, 14));
        profileName.setForeground(Color.WHITE);

        JLabel roleBadge = new JLabel("Role: Administrator");
        roleBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        roleBadge.setForeground(new Color(251, 191, 36)); // Amber 400

        profileBox.add(profileName);
        profileBox.add(Box.createVerticalStrut(3));
        profileBox.add(roleBadge);

        brandPanel.add(Box.createVerticalStrut(16));
        brandPanel.add(profileBox);

        sidebar.add(brandPanel, BorderLayout.NORTH);

        // Navigation Buttons
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);
        navPanel.setBorder(new EmptyBorder(10, 14, 10, 14));

        JButton btnDashboard = createNavButton("Dashboard", true);
        JButton btnAllTickets = createNavButton("All Tickets", false);
        JButton btnCategories = createNavButton("Manage Categories", false);
        JButton btnStaff = createNavButton("Manage Staff", false);
        JButton btnFeedback = createNavButton("Student Feedback", false);
        JButton btnReports = createNavButton("Reports", false);

        btnDashboard.addActionListener(e -> loadDashboardData());
        btnAllTickets.addActionListener(e -> openAdminTicketsFrame());
        btnCategories.addActionListener(e -> openManageCategoriesFrame());
        btnStaff.addActionListener(e -> openManageStaffFrame());
        btnFeedback.addActionListener(e -> openAdminFeedbackFrame());
        btnReports.addActionListener(e -> openAdminReportsFrame());

        navPanel.add(btnDashboard);
        navPanel.add(Box.createVerticalStrut(8));
        navPanel.add(btnAllTickets);
        navPanel.add(Box.createVerticalStrut(8));
        navPanel.add(btnCategories);
        navPanel.add(Box.createVerticalStrut(8));
        navPanel.add(btnStaff);
        navPanel.add(Box.createVerticalStrut(8));
        navPanel.add(btnFeedback);
        navPanel.add(Box.createVerticalStrut(8));
        navPanel.add(btnReports);

        sidebar.add(navPanel, BorderLayout.CENTER);

        // Bottom Logout Button
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(16, 14, 20, 14));

        JButton btnLogout = new JButton("Log Out");
        btnLogout.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnLogout.setForeground(new Color(248, 113, 113)); // Red 400
        btnLogout.setBackground(new Color(30, 41, 59));
        btnLogout.setFocusPainted(false);
        btnLogout.setBorder(new CompoundBorder(
                new LineBorder(new Color(239, 68, 68, 80), 1, true),
                new EmptyBorder(10, 14, 10, 14)
        ));
        btnLogout.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnLogout.addActionListener(e -> handleLogout());

        bottomPanel.add(btnLogout, BorderLayout.SOUTH);
        sidebar.add(bottomPanel, BorderLayout.SOUTH);

        return sidebar;
    }

    private JButton createNavButton(String text, boolean active) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
        button.setForeground(active ? Color.WHITE : new Color(203, 213, 225));
        button.setBackground(active ? BG_SIDEBAR_ACTIVE : BG_SIDEBAR);
        button.setFocusPainted(false);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        button.setPreferredSize(new Dimension(210, 40));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(new CompoundBorder(
                new LineBorder(active ? new Color(59, 130, 246) : new Color(0, 0, 0, 0), 1, true),
                new EmptyBorder(8, 16, 8, 16)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * Builds the main content view: header, 5 real-time statistic cards, and recent tickets table.
     */
    private JPanel createMainContentPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(0, 18));
        mainPanel.setBackground(BG_MAIN);
        mainPanel.setBorder(new EmptyBorder(24, 26, 24, 26));

        // 1. Header (Welcome text + Refresh button)
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        String adminName = SessionManager.getCurrentUserName();
        welcomeLabel = new JLabel("Administrator Dashboard - " + adminName);
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        welcomeLabel.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("System-wide ticket volume metrics and recent campus support requests.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_MUTED);

        titleBox.add(welcomeLabel);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);

        JPanel actionBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionBox.setOpaque(false);

        lastUpdatedLabel = new JLabel("Updating...");
        lastUpdatedLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lastUpdatedLabel.setForeground(TEXT_MUTED);

        JButton btnRefresh = new JButton("Refresh Data");
        btnRefresh.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnRefresh.setForeground(TEXT_MAIN);
        btnRefresh.setBackground(Color.WHITE);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(7, 14, 7, 14)
        ));
        btnRefresh.addActionListener(e -> loadDashboardData());

        actionBox.add(lastUpdatedLabel);
        actionBox.add(btnRefresh);

        headerPanel.add(titleBox, BorderLayout.WEST);
        headerPanel.add(actionBox, BorderLayout.EAST);

        // 2. Metrics Cards Panel (5 real database counts)
        JPanel statsPanel = new JPanel(new GridLayout(1, 5, 14, 0));
        statsPanel.setOpaque(false);

        lblTotalCount = new JLabel("-", SwingConstants.CENTER);
        lblOpenCount = new JLabel("-", SwingConstants.CENTER);
        lblInProgressCount = new JLabel("-", SwingConstants.CENTER);
        lblResolvedCount = new JLabel("-", SwingConstants.CENTER);
        lblClosedCount = new JLabel("-", SwingConstants.CENTER);

        statsPanel.add(createMetricCard("Total Tickets", lblTotalCount, COLOR_TOTAL));
        statsPanel.add(createMetricCard("Open", lblOpenCount, COLOR_OPEN));
        statsPanel.add(createMetricCard("In Progress", lblInProgressCount, COLOR_IN_PROGRESS));
        statsPanel.add(createMetricCard("Resolved", lblResolvedCount, COLOR_RESOLVED));
        statsPanel.add(createMetricCard("Closed", lblClosedCount, COLOR_CLOSED));

        // 3. Recent Global Tickets Section
        JPanel recentSection = createRecentTicketsSection();

        // Assemble Main Panel
        JPanel topWrapper = new JPanel(new BorderLayout(0, 16));
        topWrapper.setOpaque(false);
        topWrapper.add(headerPanel, BorderLayout.NORTH);
        topWrapper.add(statsPanel, BorderLayout.SOUTH);

        mainPanel.add(topWrapper, BorderLayout.NORTH);
        mainPanel.add(recentSection, BorderLayout.CENTER);

        return mainPanel;
    }

    private JPanel createMetricCard(String title, JLabel countLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(BG_CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new CompoundBorder(
                        BorderFactory.createMatteBorder(3, 0, 0, 0, accentColor),
                        new EmptyBorder(14, 16, 14, 16)
                )
        ));

        JLabel titleLabel = new JLabel(title.toUpperCase());
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        titleLabel.setForeground(TEXT_MUTED);

        countLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        countLabel.setForeground(TEXT_MAIN);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(countLabel, BorderLayout.CENTER);

        return card;
    }

    private JPanel createRecentTicketsSection() {
        JPanel sectionPanel = new JPanel(new BorderLayout(0, 10));
        sectionPanel.setOpaque(false);

        JPanel sectionHeader = new JPanel(new BorderLayout());
        sectionHeader.setOpaque(false);

        JLabel sectionTitle = new JLabel("Recent System Tickets");
        sectionTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        sectionTitle.setForeground(TEXT_MAIN);

        JButton btnViewAll = new JButton("View All Tickets ->");
        btnViewAll.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnViewAll.setForeground(new Color(37, 99, 235));
        btnViewAll.setBackground(Color.WHITE);
        btnViewAll.setFocusPainted(false);
        btnViewAll.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnViewAll.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(4, 12, 4, 12)
        ));
        btnViewAll.addActionListener(e -> openAdminTicketsFrame());

        sectionHeader.add(sectionTitle, BorderLayout.WEST);
        sectionHeader.add(btnViewAll, BorderLayout.EAST);
        sectionPanel.add(sectionHeader, BorderLayout.NORTH);

        tableCardLayout = new CardLayout();
        tableContainerPanel = new JPanel(tableCardLayout);
        tableContainerPanel.setBackground(BG_CARD);
        tableContainerPanel.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        // 1. Table View Card
        JPanel tableView = new JPanel(new BorderLayout());
        tableView.setBackground(BG_CARD);

        String[] columns = {
                "Ticket #", "Student Name / Email", "Category", "Priority", "Status", "Date Created"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Read-only admin view
            }
        };

        ticketsTable = new JTable(tableModel);
        ticketsTable.setRowHeight(36);
        ticketsTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        ticketsTable.setShowVerticalLines(false);
        ticketsTable.setShowHorizontalLines(true);
        ticketsTable.setGridColor(new Color(241, 245, 249));
        ticketsTable.setFillsViewportHeight(true);

        // Header style
        JTableHeader header = ticketsTable.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(new Color(71, 85, 105));
        header.setPreferredSize(new Dimension(0, 36));

        // Column widths
        ticketsTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        ticketsTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        ticketsTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        ticketsTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        ticketsTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        ticketsTable.getColumnModel().getColumn(5).setPreferredWidth(140);

        ticketsTable.setDefaultRenderer(Object.class, new AdminTableCellRenderer());

        JScrollPane scrollPane = new JScrollPane(ticketsTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_CARD);
        tableView.add(scrollPane, BorderLayout.CENTER);

        // 2. Empty State Card
        JPanel emptyView = createEmptyStatePanel();

        // 3. Error State Card
        JPanel errorView = createErrorStatePanel();

        // 4. Loading State Card
        JPanel loadingView = createLoadingStatePanel();

        tableContainerPanel.add(tableView, "TABLE");
        tableContainerPanel.add(emptyView, "EMPTY");
        tableContainerPanel.add(errorView, "ERROR");
        tableContainerPanel.add(loadingView, "LOADING");

        sectionPanel.add(tableContainerPanel, BorderLayout.CENTER);
        return sectionPanel;
    }

    private JPanel createEmptyStatePanel() {
        JPanel emptyPanel = new JPanel();
        emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
        emptyPanel.setBackground(BG_CARD);
        emptyPanel.setBorder(new EmptyBorder(60, 20, 60, 20));

        JLabel title = new JLabel("No Tickets in Helpdesk Database");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_MAIN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msg = new JLabel("There are currently no tickets logged across the entire system.");
        msg.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        msg.setForeground(TEXT_MUTED);
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);

        emptyPanel.add(title);
        emptyPanel.add(Box.createVerticalStrut(6));
        emptyPanel.add(msg);

        return emptyPanel;
    }

    private JPanel createErrorStatePanel() {
        JPanel errorPanel = new JPanel();
        errorPanel.setLayout(new BoxLayout(errorPanel, BoxLayout.Y_AXIS));
        errorPanel.setBackground(BG_CARD);
        errorPanel.setBorder(new EmptyBorder(50, 20, 50, 20));

        JLabel title = new JLabel("Unable to Connect to Database");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(220, 38, 38)); // Red 600
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        errorDetailLabel = new JLabel("Failed to retrieve system metrics. Please check MySQL server connection.");
        errorDetailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        errorDetailLabel.setForeground(TEXT_MUTED);
        errorDetailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnRetry = new JButton("Retry Connection");
        btnRetry.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnRetry.setForeground(Color.WHITE);
        btnRetry.setBackground(new Color(220, 38, 38));
        btnRetry.setFocusPainted(false);
        btnRetry.setBorder(new CompoundBorder(
                new LineBorder(new Color(185, 28, 28), 1, true),
                new EmptyBorder(8, 18, 8, 18)
        ));
        btnRetry.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRetry.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnRetry.addActionListener(e -> loadDashboardData());

        errorPanel.add(title);
        errorPanel.add(Box.createVerticalStrut(6));
        errorPanel.add(errorDetailLabel);
        errorPanel.add(Box.createVerticalStrut(18));
        errorPanel.add(btnRetry);

        return errorPanel;
    }

    private JPanel createLoadingStatePanel() {
        JPanel loadingPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 70));
        loadingPanel.setBackground(BG_CARD);

        JLabel lblLoading = new JLabel("Loading system statistics from database...");
        lblLoading.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        lblLoading.setForeground(TEXT_MUTED);

        loadingPanel.add(lblLoading);
        return loadingPanel;
    }

    /**
     * Executes global ticket retrieval and metrics calculation asynchronously on a background thread.
     */
    public void loadDashboardData() {
        // Enforce ADMIN role check
        if (!SessionManager.isLoggedIn() || !SessionManager.isAdmin()) {
            dispose();
            new LoginFrame().setVisible(true);
            return;
        }

        tableCardLayout.show(tableContainerPanel, "LOADING");

        SwingWorker<AdminData, Void> worker = new SwingWorker<>() {
            @Override
            protected AdminData doInBackground() {
                TicketStatistics stats = adminService.getAdminDashboardStatistics();
                List<Ticket> recentTickets = adminService.getRecentTickets(10);
                return new AdminData(stats, recentTickets);
            }

            @Override
            protected void done() {
                try {
                    AdminData data = get();
                    displayData(data);
                } catch (Exception ex) {
                    tableCardLayout.show(tableContainerPanel, "ERROR");
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    errorDetailLabel.setText("Database error: " + (msg != null ? msg : "Connection failed"));
                    lblTotalCount.setText("0");
                    lblOpenCount.setText("0");
                    lblInProgressCount.setText("0");
                    lblResolvedCount.setText("0");
                    lblClosedCount.setText("0");
                    tableModel.setRowCount(0);
                }
            }
        };

        worker.execute();
    }

    private void displayData(AdminData data) {
        // 1. Update 5 real database metric counters
        TicketStatistics stats = data.stats();
        lblTotalCount.setText(String.valueOf(stats.totalCount()));
        lblOpenCount.setText(String.valueOf(stats.openCount()));
        lblInProgressCount.setText(String.valueOf(stats.inProgressCount()));
        lblResolvedCount.setText(String.valueOf(stats.resolvedCount()));
        lblClosedCount.setText(String.valueOf(stats.closedCount()));

        // 2. Populate recent system tickets
        tableModel.setRowCount(0);
        List<Ticket> tickets = data.recentTickets();

        if (tickets.isEmpty()) {
            tableCardLayout.show(tableContainerPanel, "EMPTY");
        } else {
            for (Ticket t : tickets) {
                String studentInfo = t.getStudentName() != null ? t.getStudentName() : "Unknown Student";
                if (t.getStudentEmail() != null && !t.getStudentEmail().isBlank()) {
                    studentInfo += " (" + t.getStudentEmail() + ")";
                }

                String categoryStr = t.getCategoryName() != null ? t.getCategoryName() : "General";
                String dateStr = t.getCreatedAt() != null ? t.getCreatedAt().format(DATE_FORMATTER) : "-";

                tableModel.addRow(new Object[]{
                        t.getTicketNumber(),
                        studentInfo,
                        categoryStr,
                        t.getPriority(),
                        t.getStatus(),
                        dateStr
                });
            }
            tableCardLayout.show(tableContainerPanel, "TABLE");
        }

        lastUpdatedLabel.setText("Updated: " + java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    public void openAdminTicketsFrame() {
        AdminTicketsFrame frame = new AdminTicketsFrame(this);
        frame.setVisible(true);
        this.setVisible(false);
    }

    public void openManageCategoriesFrame() {
        ManageCategoriesFrame frame = new ManageCategoriesFrame(this);
        frame.setVisible(true);
        this.setVisible(false);
    }

    public void openManageStaffFrame() {
        ManageStaffFrame frame = new ManageStaffFrame(this);
        frame.setVisible(true);
        this.setVisible(false);
    }

    public void openAdminFeedbackFrame() {
        AdminFeedbackFrame frame = new AdminFeedbackFrame(this);
        frame.setVisible(true);
        this.setVisible(false);
    }

    public void openAdminReportsFrame() {
        AdminReportsFrame frame = new AdminReportsFrame(this);
        frame.setVisible(true);
        this.setVisible(false);
    }

    private void showPlaceholderDialog(String title, String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                title + " [Placeholder]",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void handleLogout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to log out of the Administrator Management Console?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            SessionManager.logout();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    private record AdminData(TicketStatistics stats, List<Ticket> recentTickets) {
    }

    /**
     * Accessible cell renderer ensuring status and priority communicate clearly without relying on color alone.
     */
    private static class AdminTableCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
            }

            // Priority Column (Column 3)
            if (column == 3 && value instanceof Priority priority) {
                setFont(getFont().deriveFont(Font.BOLD));
                setHorizontalAlignment(SwingConstants.CENTER);
                switch (priority) {
                    case URGENT -> {
                        setText("[!] URGENT");
                        setForeground(new Color(220, 38, 38)); // Red
                    }
                    case HIGH -> {
                        setText("[^] HIGH");
                        setForeground(new Color(217, 119, 6)); // Amber
                    }
                    case MEDIUM -> {
                        setText("[-] MEDIUM");
                        setForeground(new Color(37, 99, 235)); // Blue
                    }
                    case LOW -> {
                        setText("[v] LOW");
                        setForeground(new Color(100, 116, 139)); // Slate
                    }
                }
            }
            // Status Column (Column 4)
            else if (column == 4 && value instanceof Status status) {
                setFont(getFont().deriveFont(Font.BOLD));
                setHorizontalAlignment(SwingConstants.CENTER);
                switch (status) {
                    case OPEN -> {
                        setText("[OPEN] Open");
                        setForeground(new Color(217, 119, 6)); // Amber
                    }
                    case IN_PROGRESS -> {
                        setText("[IN PROGRESS] In Progress");
                        setForeground(new Color(79, 70, 229)); // Indigo
                    }
                    case RESOLVED -> {
                        setText("[RESOLVED] Resolved");
                        setForeground(new Color(5, 150, 105)); // Green
                    }
                    case CLOSED -> {
                        setText("[CLOSED] Closed");
                        setForeground(new Color(100, 116, 139)); // Slate
                    }
                }
            } else if (column == 0) {
                setFont(getFont().deriveFont(Font.BOLD));
                setForeground(TEXT_MAIN);
                setHorizontalAlignment(SwingConstants.LEFT);
            } else if (column == 5) {
                setFont(getFont().deriveFont(Font.PLAIN));
                setForeground(TEXT_MUTED);
                setHorizontalAlignment(SwingConstants.CENTER);
            } else {
                setFont(getFont().deriveFont(Font.PLAIN));
                setForeground(TEXT_MAIN);
                setHorizontalAlignment(SwingConstants.LEFT);
            }

            return c;
        }
    }
}

