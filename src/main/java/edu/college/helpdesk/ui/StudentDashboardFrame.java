package edu.college.helpdesk.ui;

import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.TicketStatistics;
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
 * Modern Swing Dashboard for authenticated students.
 * Displays real-time ticket statistics, recent tickets list, and navigation actions.
 */
public class StudentDashboardFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // UI Color Palette (Tailored dark slate sidebar + crisp content area)
    private static final Color BG_SIDEBAR = new Color(15, 23, 42);          // Slate 900
    private static final Color BG_SIDEBAR_HOVER = new Color(30, 41, 59);    // Slate 800
    private static final Color BG_SIDEBAR_ACTIVE = new Color(51, 65, 85);   // Slate 700
    private static final Color BG_MAIN = new Color(248, 250, 252);          // Slate 50
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);           // Slate 900
    private static final Color TEXT_MUTED = new Color(100, 116, 139);       // Slate 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240);     // Slate 200

    // Stat card colors
    private static final Color COLOR_TOTAL = new Color(59, 130, 246);       // Blue 500
    private static final Color COLOR_OPEN = new Color(245, 158, 11);        // Amber 500
    private static final Color COLOR_IN_PROGRESS = new Color(99, 102, 241); // Indigo 500
    private static final Color COLOR_RESOLVED = new Color(16, 185, 129);    // Emerald 500
    private static final Color COLOR_CLOSED = new Color(100, 116, 139);     // Slate 500

    private final TicketDao ticketDao;

    // Header & Stat labels
    private JLabel welcomeLabel;
    private JLabel lastUpdatedLabel;
    private JLabel lblTotalCount;
    private JLabel lblOpenCount;
    private JLabel lblInProgressCount;
    private JLabel lblResolvedCount;
    private JLabel lblClosedCount;

    // Content Cards (Table vs Empty vs Error vs Loading)
    private CardLayout tableCardLayout;
    private JPanel tableContainerPanel;
    private DefaultTableModel tableModel;
    private JTable ticketsTable;
    private final java.util.List<Ticket> currentRecentTickets = new java.util.ArrayList<>();

    // Error view label
    private JLabel errorDetailLabel;

    public StudentDashboardFrame() {
        this.ticketDao = new TicketDao();
        initUI();
        loadDashboardData();
    }

    public StudentDashboardFrame(TicketDao ticketDao) {
        this.ticketDao = ticketDao != null ? ticketDao : new TicketDao();
        initUI();
        loadDashboardData();
    }

    private void initUI() {
        setTitle("Student Dashboard - Online Student Helpdesk Ticket System");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(1080, 700));
        setMinimumSize(new Dimension(900, 600));

        JPanel rootPane = new JPanel(new BorderLayout());
        rootPane.setBackground(BG_MAIN);

        // Sidebar Navigation on WEST
        rootPane.add(createSidebarPanel(), BorderLayout.WEST);

        // Main Dashboard Content on CENTER
        rootPane.add(createMainContentPanel(), BorderLayout.CENTER);

        setContentPane(rootPane);
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Builds the sidebar with student branding, profile info, and navigation buttons.
     */
    private JPanel createSidebarPanel() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 700));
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

        JLabel appSubtitle = new JLabel("Student Service Desk");
        appSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        appSubtitle.setForeground(new Color(148, 163, 184)); // Slate 400

        brandPanel.add(appTitle);
        brandPanel.add(Box.createVerticalStrut(4));
        brandPanel.add(appSubtitle);

        // Student Profile Widget
        JPanel profileBox = new JPanel();
        profileBox.setLayout(new BoxLayout(profileBox, BoxLayout.Y_AXIS));
        profileBox.setOpaque(false);
        profileBox.setBorder(new CompoundBorder(
                new LineBorder(new Color(30, 41, 59), 1, true),
                new EmptyBorder(12, 12, 12, 12)
        ));

        String studentName = SessionManager.getCurrentUserName();
        JLabel profileName = new JLabel(studentName);
        profileName.setFont(new Font("Segoe UI", Font.BOLD, 14));
        profileName.setForeground(Color.WHITE);

        JLabel roleBadge = new JLabel("Role: Student");
        roleBadge.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        roleBadge.setForeground(new Color(56, 189, 248)); // Sky 400

        profileBox.add(profileName);
        profileBox.add(Box.createVerticalStrut(3));
        profileBox.add(roleBadge);

        brandPanel.add(Box.createVerticalStrut(16));
        brandPanel.add(profileBox);

        sidebar.add(brandPanel, BorderLayout.NORTH);

        // Center Nav Buttons
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);
        navPanel.setBorder(new EmptyBorder(10, 14, 10, 14));

        JButton btnDashboard = createNavButton("Dashboard", true);
        JButton btnCreateTicket = createNavButton("Create New Ticket", false);
        JButton btnMyTickets = createNavButton("My Tickets", false);

        btnDashboard.addActionListener(e -> loadDashboardData());
        btnCreateTicket.addActionListener(e -> openCreateTicketFrame());
        btnMyTickets.addActionListener(e -> openMyTicketsFrame());

        navPanel.add(btnDashboard);
        navPanel.add(Box.createVerticalStrut(8));
        navPanel.add(btnCreateTicket);
        navPanel.add(Box.createVerticalStrut(8));
        navPanel.add(btnMyTickets);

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
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.setPreferredSize(new Dimension(210, 42));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(new CompoundBorder(
                new LineBorder(active ? new Color(59, 130, 246) : new Color(0, 0, 0, 0), 1, true),
                new EmptyBorder(8, 16, 8, 16)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * Builds the main dashboard view: welcome header, statistics cards, and recent tickets table.
     */
    private JPanel createMainContentPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(0, 18));
        mainPanel.setBackground(BG_MAIN);
        mainPanel.setBorder(new EmptyBorder(24, 26, 24, 26));

        // 1. Header (Welcome text + Refresh action)
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        String studentName = SessionManager.getCurrentUserName();
        welcomeLabel = new JLabel("Welcome back, " + studentName + "!");
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        welcomeLabel.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("Overview of your support requests and ticket statuses.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_MUTED);

        titleBox.add(welcomeLabel);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);

        // Header right: Refresh Button & timestamp
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerRight.setOpaque(false);

        lastUpdatedLabel = new JLabel("Updated: Just now");
        lastUpdatedLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lastUpdatedLabel.setForeground(TEXT_MUTED);

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnRefresh.setFocusPainted(false);
        btnRefresh.setBackground(Color.WHITE);
        btnRefresh.setForeground(TEXT_MAIN);
        btnRefresh.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(6, 14, 6, 14)
        ));
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.addActionListener(e -> loadDashboardData());

        headerRight.add(lastUpdatedLabel);
        headerRight.add(btnRefresh);

        headerPanel.add(titleBox, BorderLayout.WEST);
        headerPanel.add(headerRight, BorderLayout.EAST);

        // 2. Statistics Cards Row
        JPanel statsPanel = createStatsPanel();

        // 3. Recent Tickets Section
        JPanel recentTicketsPanel = createRecentTicketsSection();

        // Assemble Top
        JPanel topContainer = new JPanel(new BorderLayout(0, 16));
        topContainer.setOpaque(false);
        topContainer.add(headerPanel, BorderLayout.NORTH);
        topContainer.add(statsPanel, BorderLayout.SOUTH);

        mainPanel.add(topContainer, BorderLayout.NORTH);
        mainPanel.add(recentTicketsPanel, BorderLayout.CENTER);

        return mainPanel;
    }

    /**
     * Creates 5 statistic cards: Total, Open, In Progress, Resolved, Closed.
     */
    private JPanel createStatsPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 5, 12, 0));
        panel.setOpaque(false);

        lblTotalCount = new JLabel("-", SwingConstants.LEFT);
        lblOpenCount = new JLabel("-", SwingConstants.LEFT);
        lblInProgressCount = new JLabel("-", SwingConstants.LEFT);
        lblResolvedCount = new JLabel("-", SwingConstants.LEFT);
        lblClosedCount = new JLabel("-", SwingConstants.LEFT);

        panel.add(createStatCard("Total Tickets", lblTotalCount, COLOR_TOTAL));
        panel.add(createStatCard("Open", lblOpenCount, COLOR_OPEN));
        panel.add(createStatCard("In Progress", lblInProgressCount, COLOR_IN_PROGRESS));
        panel.add(createStatCard("Resolved", lblResolvedCount, COLOR_RESOLVED));
        panel.add(createStatCard("Closed", lblClosedCount, COLOR_CLOSED));

        return panel;
    }

    private JPanel createStatCard(String title, JLabel countLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(BG_CARD);
        card.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor),
                new CompoundBorder(
                        new LineBorder(BORDER_COLOR, 1, true),
                        new EmptyBorder(12, 14, 12, 14)
                )
        ));

        JLabel titleLabel = new JLabel(title.toUpperCase());
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        titleLabel.setForeground(TEXT_MUTED);

        countLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        countLabel.setForeground(TEXT_MAIN);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(countLabel, BorderLayout.CENTER);

        return card;
    }

    /**
     * Builds the recent tickets section containing CardLayout (Table, Empty, Error, Loading).
     */
    private JPanel createRecentTicketsSection() {
        JPanel sectionPanel = new JPanel(new BorderLayout(0, 10));
        sectionPanel.setOpaque(false);

        // Section Title Header
        JPanel sectionHeader = new JPanel(new BorderLayout());
        sectionHeader.setOpaque(false);

        JLabel sectionTitle = new JLabel("Recent Tickets");
        sectionTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        sectionTitle.setForeground(TEXT_MAIN);

        JButton btnViewAll = new JButton("View All My Tickets ->");
        btnViewAll.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnViewAll.setForeground(new Color(37, 99, 235));
        btnViewAll.setBackground(Color.WHITE);
        btnViewAll.setFocusPainted(false);
        btnViewAll.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnViewAll.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(4, 12, 4, 12)
        ));
        btnViewAll.addActionListener(e -> openMyTicketsFrame());

        sectionHeader.add(sectionTitle, BorderLayout.WEST);
        sectionHeader.add(btnViewAll, BorderLayout.EAST);
        sectionPanel.add(sectionHeader, BorderLayout.NORTH);

        // Card Container
        tableCardLayout = new CardLayout();
        tableContainerPanel = new JPanel(tableCardLayout);
        tableContainerPanel.setBackground(BG_CARD);
        tableContainerPanel.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        // 1. Table View Card
        JPanel tableView = new JPanel(new BorderLayout());
        tableView.setBackground(BG_CARD);

        String[] columns = {"Ticket #", "Subject", "Category", "Priority", "Status", "Date Created"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Read-only dashboard table
            }
        };

        ticketsTable = new JTable(tableModel);
        ticketsTable.setRowHeight(34);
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

        // Column widths & custom cell rendering
        ticketsTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        ticketsTable.getColumnModel().getColumn(1).setPreferredWidth(320);
        ticketsTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        ticketsTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        ticketsTable.getColumnModel().getColumn(4).setPreferredWidth(100);
        ticketsTable.getColumnModel().getColumn(5).setPreferredWidth(140);

        ticketsTable.setDefaultRenderer(Object.class, new StatusPriorityCellRenderer());

        ticketsTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = ticketsTable.getSelectedRow();
                    if (row >= 0 && row < currentRecentTickets.size()) {
                        Ticket selected = currentRecentTickets.get(row);
                        new TicketDetailsFrame(selected.getId(), StudentDashboardFrame.this);
                    }
                }
            }
        });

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

        JLabel title = new JLabel("No Tickets Found");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_MAIN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msg = new JLabel("You have not submitted any helpdesk inquiries yet.");
        msg.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        msg.setForeground(TEXT_MUTED);
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnCreate = new JButton("Create Your First Ticket");
        btnCreate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnCreate.setForeground(Color.WHITE);
        btnCreate.setBackground(new Color(37, 99, 235));
        btnCreate.setFocusPainted(false);
        btnCreate.setBorder(new CompoundBorder(
                new LineBorder(new Color(29, 78, 216), 1, true),
                new EmptyBorder(8, 16, 8, 16)
        ));
        btnCreate.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCreate.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnCreate.addActionListener(e -> openCreateTicketFrame());

        emptyPanel.add(title);
        emptyPanel.add(Box.createVerticalStrut(6));
        emptyPanel.add(msg);
        emptyPanel.add(Box.createVerticalStrut(18));
        emptyPanel.add(btnCreate);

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

        errorDetailLabel = new JLabel("Failed to retrieve your tickets. Please check your MySQL connection.");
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

        JLabel lblLoading = new JLabel("Loading tickets from MySQL database...");
        lblLoading.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        lblLoading.setForeground(TEXT_MUTED);

        loadingPanel.add(lblLoading);
        return loadingPanel;
    }

    /**
     * Executes ticket retrieval and statistics calculation asynchronously on a background thread.
     */
    public void loadDashboardData() {
        Long studentId = SessionManager.getCurrentUserId();

        if (studentId == null) {
            tableCardLayout.show(tableContainerPanel, "ERROR");
            errorDetailLabel.setText("No authenticated student session found. Please log in.");
            welcomeLabel.setText("Welcome!");
            return;
        }

        // Update welcome message with fresh session data
        welcomeLabel.setText("Welcome back, " + SessionManager.getCurrentUserName() + "!");
        tableCardLayout.show(tableContainerPanel, "LOADING");

        SwingWorker<DashboardData, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardData doInBackground() {
                TicketStatistics stats = ticketDao.getStatisticsByStudentId(studentId);
                List<Ticket> recentTickets = ticketDao.findRecentByStudentId(studentId, 10);
                return new DashboardData(stats, recentTickets);
            }

            @Override
            protected void done() {
                try {
                    DashboardData data = get();
                    displayData(data);
                } catch (Exception ex) {
                    tableCardLayout.show(tableContainerPanel, "ERROR");
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    errorDetailLabel.setText("Database error: " + (msg != null ? msg : "Connection failed"));
                    // Reset stats to zero instead of displaying fake data
                    lblTotalCount.setText("0");
                    lblOpenCount.setText("0");
                    lblInProgressCount.setText("0");
                    lblResolvedCount.setText("0");
                    lblClosedCount.setText("0");
                }
            }
        };

        worker.execute();
    }

    private void displayData(DashboardData data) {
        // 1. Update statistics cards
        TicketStatistics stats = data.stats();
        lblTotalCount.setText(String.valueOf(stats.totalCount()));
        lblOpenCount.setText(String.valueOf(stats.openCount()));
        lblInProgressCount.setText(String.valueOf(stats.inProgressCount()));
        lblResolvedCount.setText(String.valueOf(stats.resolvedCount()));
        lblClosedCount.setText(String.valueOf(stats.closedCount()));

        // 2. Update table
        tableModel.setRowCount(0);
        List<Ticket> tickets = data.recentTickets();
        currentRecentTickets.clear();
        currentRecentTickets.addAll(tickets);

        if (tickets.isEmpty()) {
            tableCardLayout.show(tableContainerPanel, "EMPTY");
        } else {
            for (Ticket t : tickets) {
                String dateStr = t.getCreatedAt() != null ? t.getCreatedAt().format(DATE_FORMATTER) : "-";
                String categoryStr = t.getCategoryName() != null ? t.getCategoryName() : "General";

                tableModel.addRow(new Object[]{
                        t.getTicketNumber(),
                        t.getSubject(),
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

    private void showPlaceholderDialog(String title, String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                title + " [Placeholder]",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void openCreateTicketFrame() {
        CreateTicketFrame createFrame = new CreateTicketFrame(this);
        createFrame.setVisible(true);
    }

    public void openMyTicketsFrame() {
        MyTicketsFrame myTicketsFrame = new MyTicketsFrame(this);
        myTicketsFrame.setVisible(true);
        this.setVisible(false);
    }

    private void handleLogout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to log out of the student helpdesk portal?",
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

    private record DashboardData(TicketStatistics stats, List<Ticket> recentTickets) {
    }

    /**
     * Custom cell renderer applying status badges, priority text colors, and alternate row shading.
     */
    private static class StatusPriorityCellRenderer extends DefaultTableCellRenderer {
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
                switch (priority) {
                    case URGENT -> setForeground(new Color(220, 38, 38));   // Red
                    case HIGH -> setForeground(new Color(217, 119, 6));     // Amber
                    case MEDIUM -> setForeground(new Color(37, 99, 235));   // Blue
                    case LOW -> setForeground(new Color(100, 116, 139));    // Gray
                }
            }
            // Status Column (Column 4)
            else if (column == 4 && value instanceof Status status) {
                setFont(getFont().deriveFont(Font.BOLD));
                switch (status) {
                    case OPEN -> setForeground(new Color(217, 119, 6));        // Amber
                    case IN_PROGRESS -> setForeground(new Color(79, 70, 229)); // Indigo
                    case RESOLVED -> setForeground(new Color(5, 150, 105));    // Green
                    case CLOSED -> setForeground(new Color(100, 116, 139));    // Gray
                }
            } else {
                setForeground(TEXT_MAIN);
                setFont(getFont().deriveFont(Font.PLAIN));
            }

            return c;
        }
    }
}
