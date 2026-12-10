package edu.college.helpdesk.ui;

import edu.college.helpdesk.dao.CategoryDao;
import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.model.Category;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Modern Swing UI for authenticated students to view, search, filter, and paginate through their support tickets.
 * Strictly enforces data isolation by querying only the active student ID from SessionManager.
 */
public class MyTicketsFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // UI Color Palette matching StudentDashboardFrame
    private static final Color BG_SIDEBAR = new Color(15, 23, 42);          // Slate 900
    private static final Color BG_SIDEBAR_ACTIVE = new Color(51, 65, 85);   // Slate 700
    private static final Color BG_MAIN = new Color(248, 250, 252);          // Slate 50
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);           // Slate 900
    private static final Color TEXT_MUTED = new Color(100, 116, 139);       // Slate 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240);     // Slate 200
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);       // Blue 600
    private static final Color PRIMARY_BLUE_HOVER = new Color(29, 78, 216); // Blue 700

    private final TicketDao ticketDao;
    private final CategoryDao categoryDao;
    private final StudentDashboardFrame parentDashboard;

    // Filter Controls
    private JTextField txtSearch;
    private JComboBox<StatusItem> cmbStatus;
    private JComboBox<Category> cmbCategory;
    private JComboBox<PriorityItem> cmbPriority;
    private JButton btnApplyFilters;
    private JButton btnClearFilters;
    private JButton btnRefresh;
    private JButton btnViewDetails;

    // Table & View State
    private CardLayout cardLayout;
    private JPanel cardsPanel;
    private DefaultTableModel tableModel;
    private JTable ticketsTable;
    private JLabel errorDetailLabel;
    private JLabel emptyTitleLabel;
    private JLabel emptyDescLabel;
    private JButton btnEmptyAction;

    // Pagination State
    private int currentPage = 1;
    private int pageSize = 10;
    private int totalTickets = 0;
    private int totalPages = 1;
    private JLabel lblPageInfo;
    private JLabel lblRecordCount;
    private JButton btnFirstPage;
    private JButton btnPrevPage;
    private JButton btnNextPage;
    private JButton btnLastPage;
    private JComboBox<Integer> cmbPageSize;

    // Current page cache
    private List<Ticket> currentTicketList = new ArrayList<>();

    public MyTicketsFrame() {
        this(null);
    }

    public MyTicketsFrame(StudentDashboardFrame parentDashboard) {
        this(parentDashboard, new TicketDao(), new CategoryDao());
    }

    public MyTicketsFrame(StudentDashboardFrame parentDashboard, TicketDao ticketDao, CategoryDao categoryDao) {
        this.parentDashboard = parentDashboard;
        this.ticketDao = ticketDao != null ? ticketDao : new TicketDao();
        this.categoryDao = categoryDao != null ? categoryDao : new CategoryDao();

        initUI();
        loadCategoriesAsync();
        loadTicketsAsync();
    }

    private void initUI() {
        setTitle("My Tickets - Online Student Helpdesk Ticket System");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(1160, 740));
        setMinimumSize(new Dimension(980, 620));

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
     * Builds the sidebar with student profile and navigation buttons.
     */
    private JPanel createSidebarPanel() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 740));
        sidebar.setBackground(BG_SIDEBAR);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(30, 41, 59)));

        // Brand header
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

        JButton btnDashboard = createNavButton("Dashboard", false);
        JButton btnCreateTicket = createNavButton("Create New Ticket", false);
        JButton btnMyTickets = createNavButton("My Tickets", true); // Active

        btnDashboard.addActionListener(e -> navigateBackToDashboard());
        btnCreateTicket.addActionListener(e -> openCreateTicketFrame());
        btnMyTickets.addActionListener(e -> loadTicketsAsync());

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
     * Builds the main content area with header, search/filter toolbar, table, and pagination controls.
     */
    private JPanel createMainContentPanel() {
        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setBackground(BG_MAIN);
        main.setBorder(new EmptyBorder(22, 26, 22, 26));

        // 1. Top Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel titleLabel = new JLabel("My Tickets");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(TEXT_MAIN);

        JLabel subtitleLabel = new JLabel("Filter, search, and track all support tickets submitted under your student account.");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitleLabel.setForeground(TEXT_MUTED);

        titleBox.add(titleLabel);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitleLabel);

        // Header Actions
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerActions.setOpaque(false);

        JButton btnBack = new JButton("<- Back to Dashboard");
        btnBack.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnBack.setForeground(TEXT_MAIN);
        btnBack.setBackground(Color.WHITE);
        btnBack.setFocusPainted(false);
        btnBack.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(8, 14, 8, 14)
        ));
        btnBack.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnBack.addActionListener(e -> navigateBackToDashboard());

        JButton btnNewTicket = new JButton("+ New Ticket");
        btnNewTicket.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnNewTicket.setForeground(Color.WHITE);
        btnNewTicket.setBackground(PRIMARY_BLUE);
        btnNewTicket.setFocusPainted(false);
        btnNewTicket.setBorder(new CompoundBorder(
                new LineBorder(PRIMARY_BLUE_HOVER, 1, true),
                new EmptyBorder(8, 16, 8, 16)
        ));
        btnNewTicket.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnNewTicket.addActionListener(e -> openCreateTicketFrame());

        headerActions.add(btnBack);
        headerActions.add(btnNewTicket);

        headerPanel.add(titleBox, BorderLayout.WEST);
        headerPanel.add(headerActions, BorderLayout.EAST);

        // 2. Center Wrapper (Filter card + Table card layout)
        JPanel centerWrapper = new JPanel(new BorderLayout(0, 12));
        centerWrapper.setOpaque(false);

        centerWrapper.add(createFilterToolbar(), BorderLayout.NORTH);
        centerWrapper.add(createTableSection(), BorderLayout.CENTER);

        main.add(headerPanel, BorderLayout.NORTH);
        main.add(centerWrapper, BorderLayout.CENTER);

        return main;
    }

    /**
     * Builds the search and filter card bar with search field, combo boxes, and filter actions.
     */
    private JPanel createFilterToolbar() {
        JPanel filterCard = new JPanel(new GridBagLayout());
        filterCard.setBackground(BG_CARD);
        filterCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(14, 16, 14, 16)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Search Field
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.35;
        JPanel searchBox = new JPanel(new BorderLayout(4, 0));
        searchBox.setOpaque(false);
        JLabel lblSearch = new JLabel("Search:");
        lblSearch.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblSearch.setForeground(TEXT_MAIN);

        txtSearch = new JTextField();
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtSearch.setToolTipText("Enter Ticket Number or Subject keyword");
        txtSearch.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        txtSearch.addActionListener(e -> applyFilters()); // Pressing Enter searches

        searchBox.add(lblSearch, BorderLayout.WEST);
        searchBox.add(txtSearch, BorderLayout.CENTER);
        filterCard.add(searchBox, gbc);

        // Status Combo Box
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 0.20;
        JPanel statusBox = new JPanel(new BorderLayout(4, 0));
        statusBox.setOpaque(false);
        JLabel lblStatus = new JLabel("Status:");
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblStatus.setForeground(TEXT_MAIN);

        cmbStatus = new JComboBox<>(new StatusItem[]{
                new StatusItem(null, "All Statuses"),
                new StatusItem(Status.OPEN, "Open"),
                new StatusItem(Status.IN_PROGRESS, "In Progress"),
                new StatusItem(Status.RESOLVED, "Resolved"),
                new StatusItem(Status.CLOSED, "Closed")
        });
        cmbStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbStatus.setBackground(Color.WHITE);
        cmbStatus.addActionListener(e -> applyFilters());

        statusBox.add(lblStatus, BorderLayout.WEST);
        statusBox.add(cmbStatus, BorderLayout.CENTER);
        filterCard.add(statusBox, gbc);

        // Category Combo Box
        gbc.gridx = 2;
        gbc.gridy = 0;
        gbc.weightx = 0.25;
        JPanel catBox = new JPanel(new BorderLayout(4, 0));
        catBox.setOpaque(false);
        JLabel lblCat = new JLabel("Category:");
        lblCat.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCat.setForeground(TEXT_MAIN);

        cmbCategory = new JComboBox<>();
        cmbCategory.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbCategory.setBackground(Color.WHITE);
        cmbCategory.addItem(new Category(0, "All Categories", "", true));
        cmbCategory.addActionListener(e -> applyFilters());

        catBox.add(lblCat, BorderLayout.WEST);
        catBox.add(cmbCategory, BorderLayout.CENTER);
        filterCard.add(catBox, gbc);

        // Priority Combo Box
        gbc.gridx = 3;
        gbc.gridy = 0;
        gbc.weightx = 0.20;
        JPanel priBox = new JPanel(new BorderLayout(4, 0));
        priBox.setOpaque(false);
        JLabel lblPri = new JLabel("Priority:");
        lblPri.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblPri.setForeground(TEXT_MAIN);

        cmbPriority = new JComboBox<>(new PriorityItem[]{
                new PriorityItem(null, "All Priorities"),
                new PriorityItem(Priority.LOW, "Low"),
                new PriorityItem(Priority.MEDIUM, "Medium"),
                new PriorityItem(Priority.HIGH, "High"),
                new PriorityItem(Priority.URGENT, "Urgent")
        });
        cmbPriority.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbPriority.setBackground(Color.WHITE);
        cmbPriority.addActionListener(e -> applyFilters());

        priBox.add(lblPri, BorderLayout.WEST);
        priBox.add(cmbPriority, BorderLayout.CENTER);
        filterCard.add(priBox, gbc);

        // Row 1: Action Buttons
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JPanel btnBar = new JPanel(new BorderLayout());
        btnBar.setOpaque(false);
        btnBar.setBorder(new EmptyBorder(6, 0, 0, 0));

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftActions.setOpaque(false);

        btnApplyFilters = new JButton("Apply Filters");
        btnApplyFilters.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnApplyFilters.setForeground(Color.WHITE);
        btnApplyFilters.setBackground(PRIMARY_BLUE);
        btnApplyFilters.setFocusPainted(false);
        btnApplyFilters.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnApplyFilters.setBorder(new CompoundBorder(
                new LineBorder(PRIMARY_BLUE_HOVER, 1, true),
                new EmptyBorder(6, 14, 6, 14)
        ));
        btnApplyFilters.addActionListener(e -> applyFilters());

        btnClearFilters = new JButton("Clear Filters");
        btnClearFilters.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnClearFilters.setForeground(TEXT_MAIN);
        btnClearFilters.setBackground(Color.WHITE);
        btnClearFilters.setFocusPainted(false);
        btnClearFilters.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClearFilters.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(6, 14, 6, 14)
        ));
        btnClearFilters.addActionListener(e -> clearFilters());

        btnRefresh = new JButton("Refresh");
        btnRefresh.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnRefresh.setForeground(TEXT_MAIN);
        btnRefresh.setBackground(Color.WHITE);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(6, 14, 6, 14)
        ));
        btnRefresh.addActionListener(e -> loadTicketsAsync());

        leftActions.add(btnApplyFilters);
        leftActions.add(btnClearFilters);
        leftActions.add(btnRefresh);

        // Right Action: View Details
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);

        btnViewDetails = new JButton("View Details");
        btnViewDetails.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnViewDetails.setForeground(PRIMARY_BLUE);
        btnViewDetails.setBackground(new Color(238, 242, 255)); // Indigo 50
        btnViewDetails.setFocusPainted(false);
        btnViewDetails.setEnabled(false); // Enabled when table row is selected
        btnViewDetails.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnViewDetails.setBorder(new CompoundBorder(
                new LineBorder(new Color(199, 210, 254), 1, true),
                new EmptyBorder(6, 16, 6, 16)
        ));
        btnViewDetails.addActionListener(e -> openSelectedTicketDetails());

        rightActions.add(btnViewDetails);

        btnBar.add(leftActions, BorderLayout.WEST);
        btnBar.add(rightActions, BorderLayout.EAST);

        filterCard.add(btnBar, gbc);

        return filterCard;
    }

    /**
     * Builds the main table section enclosed in a CardLayout (TABLE, EMPTY, ERROR, LOADING).
     */
    private JPanel createTableSection() {
        JPanel sectionPanel = new JPanel(new BorderLayout());
        sectionPanel.setOpaque(false);

        cardLayout = new CardLayout();
        cardsPanel = new JPanel(cardLayout);
        cardsPanel.setBackground(BG_CARD);
        cardsPanel.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        // 1. Table View Card
        JPanel tableView = new JPanel(new BorderLayout());
        tableView.setBackground(BG_CARD);

        String[] columns = {
                "Ticket Number", "Subject", "Category", "Priority", "Status", "Created Date", "Updated Date"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Read-only table
            }
        };

        ticketsTable = new JTable(tableModel);
        ticketsTable.setRowHeight(36);
        ticketsTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        ticketsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ticketsTable.setShowVerticalLines(false);
        ticketsTable.setShowHorizontalLines(true);
        ticketsTable.setGridColor(new Color(241, 245, 249));
        ticketsTable.setFillsViewportHeight(true);

        // Header style
        JTableHeader header = ticketsTable.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(new Color(248, 250, 252));
        header.setForeground(new Color(71, 85, 105));
        header.setPreferredSize(new Dimension(0, 38));

        // Column widths
        ticketsTable.getColumnModel().getColumn(0).setPreferredWidth(140); // Ticket Number
        ticketsTable.getColumnModel().getColumn(1).setPreferredWidth(280); // Subject
        ticketsTable.getColumnModel().getColumn(2).setPreferredWidth(130); // Category
        ticketsTable.getColumnModel().getColumn(3).setPreferredWidth(100); // Priority
        ticketsTable.getColumnModel().getColumn(4).setPreferredWidth(120); // Status
        ticketsTable.getColumnModel().getColumn(5).setPreferredWidth(130); // Created Date
        ticketsTable.getColumnModel().getColumn(6).setPreferredWidth(130); // Updated Date

        // Custom Cell Renderer
        ticketsTable.setDefaultRenderer(Object.class, new MyTicketsCellRenderer());

        // Selection Listener
        ticketsTable.getSelectionModel().addListSelectionListener(e -> {
            boolean hasSelection = ticketsTable.getSelectedRow() != -1;
            btnViewDetails.setEnabled(hasSelection);
        });

        // Double-click to open TicketDetailsFrame
        ticketsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && ticketsTable.getSelectedRow() != -1) {
                    openSelectedTicketDetails();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(ticketsTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_CARD);

        tableView.add(scrollPane, BorderLayout.CENTER);
        tableView.add(createPaginationBar(), BorderLayout.SOUTH);

        // 2. Empty State Card
        JPanel emptyView = createEmptyStatePanel();

        // 3. Error State Card
        JPanel errorView = createErrorStatePanel();

        // 4. Loading State Card
        JPanel loadingView = createLoadingStatePanel();

        cardsPanel.add(tableView, "TABLE");
        cardsPanel.add(emptyView, "EMPTY");
        cardsPanel.add(errorView, "ERROR");
        cardsPanel.add(loadingView, "LOADING");

        sectionPanel.add(cardsPanel, BorderLayout.CENTER);
        return sectionPanel;
    }

    /**
     * Builds the pagination bar with page navigation controls, page size selector, and records summary.
     */
    private JPanel createPaginationBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(248, 250, 252));
        bar.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(8, 16, 8, 16)
        ));

        // Left: Record summary
        lblRecordCount = new JLabel("Showing 0 of 0 tickets");
        lblRecordCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblRecordCount.setForeground(TEXT_MUTED);

        // Center: Page navigation buttons
        JPanel navButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        navButtons.setOpaque(false);

        btnFirstPage = createPaginationButton("<<", "First Page");
        btnPrevPage = createPaginationButton("<", "Previous Page");
        lblPageInfo = new JLabel("Page 1 of 1");
        lblPageInfo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblPageInfo.setForeground(TEXT_MAIN);
        lblPageInfo.setBorder(new EmptyBorder(0, 8, 0, 8));

        btnNextPage = createPaginationButton(">", "Next Page");
        btnLastPage = createPaginationButton(">>", "Last Page");

        btnFirstPage.addActionListener(e -> {
            if (currentPage > 1) {
                currentPage = 1;
                loadTicketsAsync();
            }
        });

        btnPrevPage.addActionListener(e -> {
            if (currentPage > 1) {
                currentPage--;
                loadTicketsAsync();
            }
        });

        btnNextPage.addActionListener(e -> {
            if (currentPage < totalPages) {
                currentPage++;
                loadTicketsAsync();
            }
        });

        btnLastPage.addActionListener(e -> {
            if (currentPage < totalPages) {
                currentPage = totalPages;
                loadTicketsAsync();
            }
        });

        navButtons.add(btnFirstPage);
        navButtons.add(btnPrevPage);
        navButtons.add(lblPageInfo);
        navButtons.add(btnNextPage);
        navButtons.add(btnLastPage);

        // Right: Page Size Selector
        JPanel pageSizeBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pageSizeBox.setOpaque(false);

        JLabel lblSize = new JLabel("Per page:");
        lblSize.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSize.setForeground(TEXT_MUTED);

        cmbPageSize = new JComboBox<>(new Integer[]{10, 25, 50});
        cmbPageSize.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbPageSize.setBackground(Color.WHITE);
        cmbPageSize.setSelectedItem(pageSize);
        cmbPageSize.addActionListener(e -> {
            Integer selected = (Integer) cmbPageSize.getSelectedItem();
            if (selected != null && selected != pageSize) {
                pageSize = selected;
                currentPage = 1;
                loadTicketsAsync();
            }
        });

        pageSizeBox.add(lblSize);
        pageSizeBox.add(cmbPageSize);

        bar.add(lblRecordCount, BorderLayout.WEST);
        bar.add(navButtons, BorderLayout.CENTER);
        bar.add(pageSizeBox, BorderLayout.EAST);

        return bar;
    }

    private JButton createPaginationButton(String text, String tooltip) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setForeground(TEXT_MAIN);
        btn.setBackground(Color.WHITE);
        btn.setToolTipText(tooltip);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(34, 26));
        btn.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(2, 4, 2, 4)
        ));
        return btn;
    }

    private JPanel createEmptyStatePanel() {
        JPanel emptyPanel = new JPanel();
        emptyPanel.setLayout(new BoxLayout(emptyPanel, BoxLayout.Y_AXIS));
        emptyPanel.setBackground(BG_CARD);
        emptyPanel.setBorder(new EmptyBorder(80, 20, 80, 20));

        emptyTitleLabel = new JLabel("No Tickets Found");
        emptyTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        emptyTitleLabel.setForeground(TEXT_MAIN);
        emptyTitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        emptyDescLabel = new JLabel("You have not submitted any helpdesk requests yet.");
        emptyDescLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        emptyDescLabel.setForeground(TEXT_MUTED);
        emptyDescLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnEmptyAction = new JButton("Create Your First Ticket");
        btnEmptyAction.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnEmptyAction.setForeground(Color.WHITE);
        btnEmptyAction.setBackground(PRIMARY_BLUE);
        btnEmptyAction.setFocusPainted(false);
        btnEmptyAction.setBorder(new CompoundBorder(
                new LineBorder(PRIMARY_BLUE_HOVER, 1, true),
                new EmptyBorder(8, 18, 8, 18)
        ));
        btnEmptyAction.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEmptyAction.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnEmptyAction.addActionListener(e -> openCreateTicketFrame());

        emptyPanel.add(emptyTitleLabel);
        emptyPanel.add(Box.createVerticalStrut(6));
        emptyPanel.add(emptyDescLabel);
        emptyPanel.add(Box.createVerticalStrut(20));
        emptyPanel.add(btnEmptyAction);

        return emptyPanel;
    }

    private JPanel createErrorStatePanel() {
        JPanel errorPanel = new JPanel();
        errorPanel.setLayout(new BoxLayout(errorPanel, BoxLayout.Y_AXIS));
        errorPanel.setBackground(BG_CARD);
        errorPanel.setBorder(new EmptyBorder(70, 20, 70, 20));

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
                new EmptyBorder(8, 20, 8, 20)
        ));
        btnRetry.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRetry.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnRetry.addActionListener(e -> loadTicketsAsync());

        errorPanel.add(title);
        errorPanel.add(Box.createVerticalStrut(6));
        errorPanel.add(errorDetailLabel);
        errorPanel.add(Box.createVerticalStrut(20));
        errorPanel.add(btnRetry);

        return errorPanel;
    }

    private JPanel createLoadingStatePanel() {
        JPanel loadingPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 90));
        loadingPanel.setBackground(BG_CARD);

        JLabel lblLoading = new JLabel("Loading your tickets from MySQL database...");
        lblLoading.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        lblLoading.setForeground(TEXT_MUTED);

        loadingPanel.add(lblLoading);
        return loadingPanel;
    }

    /**
     * Loads categories asynchronously for the category filter dropdown.
     */
    private void loadCategoriesAsync() {
        SwingWorker<List<Category>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Category> doInBackground() {
                return categoryDao.findAllActive();
            }

            @Override
            protected void done() {
                try {
                    List<Category> categories = get();
                    for (Category cat : categories) {
                        cmbCategory.addItem(cat);
                    }
                } catch (Exception ignored) {
                    // Category dropdown will retain "All Categories" default fallback
                }
            }
        };
        worker.execute();
    }

    /**
     * Executes ticket search, filtering, and pagination asynchronously.
     * Enforces student ownership by supplying only SessionManager.getCurrentUserId().
     */
    public void loadTicketsAsync() {
        Long studentId = SessionManager.getCurrentUserId();

        if (studentId == null) {
            cardLayout.show(cardsPanel, "ERROR");
            errorDetailLabel.setText("No authenticated student session found. Please log in.");
            return;
        }

        // Show loading card
        cardLayout.show(cardsPanel, "LOADING");
        btnViewDetails.setEnabled(false);

        // Read filter parameters
        String search = txtSearch != null ? txtSearch.getText().trim() : "";
        StatusItem statusItem = cmbStatus != null ? (StatusItem) cmbStatus.getSelectedItem() : null;
        Status status = statusItem != null ? statusItem.status() : null;

        Category selectedCat = cmbCategory != null ? (Category) cmbCategory.getSelectedItem() : null;
        Integer categoryId = (selectedCat != null && selectedCat.getId() != null && selectedCat.getId() > 0)
                ? selectedCat.getId() : null;

        PriorityItem priorityItem = cmbPriority != null ? (PriorityItem) cmbPriority.getSelectedItem() : null;
        Priority priority = priorityItem != null ? priorityItem.priority() : null;

        final int targetPage = currentPage;
        final int targetPageSize = pageSize;

        SwingWorker<TicketQueryResult, Void> worker = new SwingWorker<>() {
            @Override
            protected TicketQueryResult doInBackground() {
                int totalCount = ticketDao.countFilteredByStudent(studentId, search, status, categoryId, priority);
                int calcTotalPages = Math.max(1, (int) Math.ceil((double) totalCount / targetPageSize));

                int resolvedPage = targetPage;
                if (resolvedPage > calcTotalPages) {
                    resolvedPage = calcTotalPages;
                }

                int offset = (resolvedPage - 1) * targetPageSize;
                List<Ticket> tickets = ticketDao.findFilteredByStudent(
                        studentId, search, status, categoryId, priority, offset, targetPageSize
                );

                return new TicketQueryResult(tickets, totalCount, resolvedPage, calcTotalPages);
            }

            @Override
            protected void done() {
                try {
                    TicketQueryResult result = get();
                    displayTickets(result, search, status, categoryId, priority);
                } catch (Exception ex) {
                    cardLayout.show(cardsPanel, "ERROR");
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    errorDetailLabel.setText("Database error: " + (msg != null ? msg : "Connection failed"));
                    tableModel.setRowCount(0);
                    currentTicketList.clear();
                    lblRecordCount.setText("Showing 0 of 0 tickets");
                    lblPageInfo.setText("Page 1 of 1");
                }
            }
        };

        worker.execute();
    }

    private void displayTickets(TicketQueryResult result, String search, Status status,
                                Integer categoryId, Priority priority) {
        this.totalTickets = result.totalCount();
        this.currentPage = result.currentPage();
        this.totalPages = result.totalPages();
        this.currentTicketList = result.tickets();

        tableModel.setRowCount(0);

        boolean isFilterActive = (search != null && !search.isEmpty()) || status != null || categoryId != null || priority != null;

        if (result.tickets().isEmpty()) {
            if (isFilterActive) {
                emptyTitleLabel.setText("No Matching Tickets");
                emptyDescLabel.setText("No tickets match your search or filter criteria. Try clearing filters.");
                btnEmptyAction.setText("Clear Filters");
                for (var al : btnEmptyAction.getActionListeners()) {
                    btnEmptyAction.removeActionListener(al);
                }
                btnEmptyAction.addActionListener(e -> clearFilters());
            } else {
                emptyTitleLabel.setText("No Tickets Found");
                emptyDescLabel.setText("You have not submitted any helpdesk inquiries yet.");
                btnEmptyAction.setText("Create Your First Ticket");
                for (var al : btnEmptyAction.getActionListeners()) {
                    btnEmptyAction.removeActionListener(al);
                }
                btnEmptyAction.addActionListener(e -> openCreateTicketFrame());
            }
            cardLayout.show(cardsPanel, "EMPTY");
        } else {
            for (Ticket t : result.tickets()) {
                String catName = t.getCategoryName() != null ? t.getCategoryName() : "General";
                String createdStr = t.getCreatedAt() != null ? t.getCreatedAt().format(DATE_FORMATTER) : "-";
                String updatedStr = t.getUpdatedAt() != null ? t.getUpdatedAt().format(DATE_FORMATTER) : createdStr;

                tableModel.addRow(new Object[]{
                        t.getTicketNumber(),
                        t.getSubject(),
                        catName,
                        t.getPriority(),
                        t.getStatus(),
                        createdStr,
                        updatedStr
                });
            }
            cardLayout.show(cardsPanel, "TABLE");
        }

        // Update pagination controls
        int startRecord = totalTickets == 0 ? 0 : (currentPage - 1) * pageSize + 1;
        int endRecord = Math.min(currentPage * pageSize, totalTickets);
        lblRecordCount.setText(String.format("Showing %d - %d of %d tickets", startRecord, endRecord, totalTickets));
        lblPageInfo.setText(String.format("Page %d of %d", currentPage, totalPages));

        btnFirstPage.setEnabled(currentPage > 1);
        btnPrevPage.setEnabled(currentPage > 1);
        btnNextPage.setEnabled(currentPage < totalPages);
        btnLastPage.setEnabled(currentPage < totalPages);
    }

    private void applyFilters() {
        this.currentPage = 1;
        loadTicketsAsync();
    }

    private void clearFilters() {
        txtSearch.setText("");
        if (cmbStatus.getItemCount() > 0) cmbStatus.setSelectedIndex(0);
        if (cmbCategory.getItemCount() > 0) cmbCategory.setSelectedIndex(0);
        if (cmbPriority.getItemCount() > 0) cmbPriority.setSelectedIndex(0);

        this.currentPage = 1;
        loadTicketsAsync();
    }

    private void openSelectedTicketDetails() {
        int selectedRow = ticketsTable.getSelectedRow();
        if (selectedRow == -1 || selectedRow >= currentTicketList.size()) {
            JOptionPane.showMessageDialog(this,
                    "Please select a ticket from the table to view its details.",
                    "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Ticket selectedTicket = currentTicketList.get(selectedRow);
        // Pass only the ticket ID/number and parent frame; TicketDetailsFrame re-verifies ownership in DAO
        new TicketDetailsFrame(selectedTicket.getId(), this);
    }

    private void openCreateTicketFrame() {
        CreateTicketFrame createFrame = new CreateTicketFrame(parentDashboard);
        createFrame.setVisible(true);
    }

    private void navigateBackToDashboard() {
        if (parentDashboard != null) {
            parentDashboard.setVisible(true);
            parentDashboard.toFront();
            parentDashboard.loadDashboardData();
        } else {
            new StudentDashboardFrame().setVisible(true);
        }
        dispose();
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
            if (parentDashboard != null) {
                parentDashboard.dispose();
            }
            new LoginFrame().setVisible(true);
        }
    }

    // Helper record types
    public record StatusItem(Status status, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    public record PriorityItem(Priority priority, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record TicketQueryResult(List<Ticket> tickets, int totalCount, int currentPage, int totalPages) {
    }

    /**
     * Custom TableCellRenderer ensuring status and priority are clearly communicated
     * using explicit text badges, icons, and colors, never relying on color alone.
     */
    private static class MyTicketsCellRenderer extends DefaultTableCellRenderer {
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
                        setForeground(new Color(220, 38, 38)); // Red 600
                        setToolTipText("Priority: Urgent - Immediate attention required");
                    }
                    case HIGH -> {
                        setText("[^] HIGH");
                        setForeground(new Color(217, 119, 6)); // Amber 600
                        setToolTipText("Priority: High - Elevate resolution speed");
                    }
                    case MEDIUM -> {
                        setText("[-] MEDIUM");
                        setForeground(new Color(37, 99, 235)); // Blue 600
                        setToolTipText("Priority: Medium - Standard response timeline");
                    }
                    case LOW -> {
                        setText("[v] LOW");
                        setForeground(new Color(100, 116, 139)); // Slate 500
                        setToolTipText("Priority: Low - Routine inquiry");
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
                        setForeground(new Color(217, 119, 6)); // Amber 600
                        setToolTipText("Status: Open - Ticket logged and waiting for review");
                    }
                    case IN_PROGRESS -> {
                        setText("[IN PROGRESS] In Progress");
                        setForeground(new Color(79, 70, 229)); // Indigo 600
                        setToolTipText("Status: In Progress - Support staff is actively investigating");
                    }
                    case RESOLVED -> {
                        setText("[RESOLVED] Resolved");
                        setForeground(new Color(5, 150, 105)); // Emerald 600
                        setToolTipText("Status: Resolved - Solution has been provided");
                    }
                    case CLOSED -> {
                        setText("[CLOSED] Closed");
                        setForeground(new Color(100, 116, 139)); // Slate 500
                        setToolTipText("Status: Closed - Inactivity or inquiry finalized");
                    }
                }
            } else if (column == 0) {
                setFont(getFont().deriveFont(Font.BOLD));
                setForeground(TEXT_MAIN);
                setHorizontalAlignment(SwingConstants.LEFT);
                setToolTipText(null);
            } else if (column == 5 || column == 6) {
                setFont(getFont().deriveFont(Font.PLAIN));
                setForeground(TEXT_MUTED);
                setHorizontalAlignment(SwingConstants.CENTER);
                setToolTipText(null);
            } else {
                setFont(getFont().deriveFont(Font.PLAIN));
                setForeground(TEXT_MAIN);
                setHorizontalAlignment(SwingConstants.LEFT);
                setToolTipText(null);
            }

            return c;
        }
    }
}

