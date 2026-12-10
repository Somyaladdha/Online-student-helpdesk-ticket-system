package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.ReportData;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.util.CsvExportUtil;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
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
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Enterprise Administrative Reports & Analytics Console.
 * Restricted to authenticated administrators.
 * Calculates real-time helpdesk metrics across selectable date ranges,
 * category and priority distributions, statistical average resolution time,
 * detailed audit logs, and injection-safe CSV export.
 */
public class AdminReportsFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter INPUT_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // UI Palette consistent with system styling
    private static final Color BG_MAIN = new Color(248, 250, 252);          // Slate 50
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);           // Slate 900
    private static final Color TEXT_MUTED = new Color(100, 116, 139);       // Slate 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240);     // Slate 200
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);       // Blue 600

    private static final Color COLOR_TOTAL = new Color(59, 130, 246);       // Blue 500
    private static final Color COLOR_OPEN = new Color(245, 158, 11);        // Amber 500
    private static final Color COLOR_IN_PROGRESS = new Color(99, 102, 241); // Indigo 500
    private static final Color COLOR_RESOLVED = new Color(16, 185, 129);    // Emerald 500
    private static final Color COLOR_CLOSED = new Color(100, 116, 139);     // Slate 500

    private final AdminService adminService;
    private final JFrame parentFrame;

    // Filters
    private JComboBox<String> cmbDatePreset;
    private JTextField txtStartDate;
    private JTextField txtEndDate;

    // Volume Metric Labels
    private JLabel lblTotalCount;
    private JLabel lblOpenCount;
    private JLabel lblInProgressCount;
    private JLabel lblResolvedCount;
    private JLabel lblClosedCount;
    private JLabel lblAvgResolution;

    // Tables
    private DefaultTableModel categoryTableModel;
    private JTable categoryTable;
    private DefaultTableModel priorityTableModel;
    private JTable priorityTable;
    private DefaultTableModel ticketLogTableModel;
    private JTable ticketLogTable;
    private JLabel lblLogCount;

    // Card state
    private CardLayout contentCardLayout;
    private JPanel contentContainerPanel;
    private JLabel errorDetailLabel;

    private ReportData currentReportData;

    public AdminReportsFrame() {
        this(null, new AdminService());
    }

    public AdminReportsFrame(JFrame parentFrame) {
        this(parentFrame, new AdminService());
    }

    public AdminReportsFrame(JFrame parentFrame, AdminService adminService) {
        this.parentFrame = parentFrame;
        this.adminService = adminService != null ? adminService : new AdminService();

        // Enforce ADMIN role in constructor
        if (!SessionManager.isLoggedIn() || !SessionManager.isAdmin()) {
            JOptionPane.showMessageDialog(
                    parentFrame,
                    "Access Denied: Administrator role required to view management reports and analytics.",
                    "Unauthorized Access",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        initUI();
        applyPresetDateRange(0); // All time default
        loadReportData();
    }

    private void initUI() {
        setTitle("Reports & Service Analytics - Helpdesk Administration");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(1160, 780));
        setMinimumSize(new Dimension(960, 640));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_MAIN);

        root.add(createHeaderPanel(), BorderLayout.NORTH);
        root.add(createCenterPanel(), BorderLayout.CENTER);
        root.add(createBottomPanel(), BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(parentFrame);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(18, 24, 18, 24)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("System Reports & Analytics");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("Real-time campus ticket volumes, category distributions, resolution durations, and exportable logs.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_MUTED);

        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitle);

        JPanel actionBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionBox.setOpaque(false);

        JButton btnBack = createStyledButton("<- Back to Dashboard", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnBack.addActionListener(e -> {
            if (parentFrame != null) {
                parentFrame.setVisible(true);
                parentFrame.toFront();
            }
            dispose();
        });

        JButton btnExport = createStyledButton("Export to CSV", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnExport.addActionListener(e -> handleExportCsv());

        JButton btnRefresh = createStyledButton("Refresh", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnRefresh.addActionListener(e -> loadReportData());

        actionBox.add(btnBack);
        actionBox.add(btnRefresh);
        actionBox.add(btnExport);

        header.add(titleBox, BorderLayout.WEST);
        header.add(actionBox, BorderLayout.EAST);

        return header;
    }

    private JPanel createCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(16, 24, 12, 24));

        // 1. Date Filter Toolbar
        center.add(createDateFilterBar(), BorderLayout.NORTH);

        // 2. Content Container (Cards: Data, Loading, Error)
        contentCardLayout = new CardLayout();
        contentContainerPanel = new JPanel(contentCardLayout);
        contentContainerPanel.setOpaque(false);

        contentContainerPanel.add(createReportDataView(), "DATA");
        contentContainerPanel.add(createLoadingView(), "LOADING");
        contentContainerPanel.add(createErrorView(), "ERROR");

        center.add(contentContainerPanel, BorderLayout.CENTER);

        return center;
    }

    private JPanel createDateFilterBar() {
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        filterBar.setBackground(BG_CARD);
        filterBar.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(4, 12, 4, 12)
        ));

        JLabel lblRange = new JLabel("Date Window:");
        lblRange.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblRange.setForeground(TEXT_MAIN);

        cmbDatePreset = new JComboBox<>(new String[]{
                "All Time",
                "Today",
                "Last 7 Days",
                "Last 30 Days",
                "This Month",
                "Custom Date Range"
        });
        cmbDatePreset.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbDatePreset.setBackground(Color.WHITE);
        cmbDatePreset.addActionListener(e -> {
            int idx = cmbDatePreset.getSelectedIndex();
            applyPresetDateRange(idx);
            if (idx != 5) { // If not custom, immediately trigger load
                loadReportData();
            }
        });

        JLabel lblFrom = new JLabel("From:");
        lblFrom.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblFrom.setForeground(TEXT_MUTED);

        txtStartDate = new JTextField(10);
        txtStartDate.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtStartDate.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(4, 6, 4, 6)));

        JLabel lblTo = new JLabel("To:");
        lblTo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTo.setForeground(TEXT_MUTED);

        txtEndDate = new JTextField(10);
        txtEndDate.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtEndDate.setBorder(new CompoundBorder(new LineBorder(BORDER_COLOR, 1), new EmptyBorder(4, 6, 4, 6)));

        JButton btnApply = createStyledButton("Apply Filter", PRIMARY_BLUE, Color.WHITE, new Color(29, 78, 216));
        btnApply.addActionListener(e -> loadReportData());

        JButton btnReset = createStyledButton("Reset (All Time)", Color.WHITE, TEXT_MAIN, BORDER_COLOR);
        btnReset.addActionListener(e -> {
            cmbDatePreset.setSelectedIndex(0);
            applyPresetDateRange(0);
            loadReportData();
        });

        filterBar.add(lblRange);
        filterBar.add(cmbDatePreset);
        filterBar.add(lblFrom);
        filterBar.add(txtStartDate);
        filterBar.add(lblTo);
        filterBar.add(txtEndDate);
        filterBar.add(btnApply);
        filterBar.add(btnReset);

        return filterBar;
    }

    private JPanel createReportDataView() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setOpaque(false);

        // Top: KPI Cards (Volume & Average Resolution Time)
        JPanel kpiContainer = new JPanel(new GridLayout(1, 6, 12, 0));
        kpiContainer.setOpaque(false);

        lblTotalCount = new JLabel("0");
        lblOpenCount = new JLabel("0");
        lblInProgressCount = new JLabel("0");
        lblResolvedCount = new JLabel("0");
        lblClosedCount = new JLabel("0");
        lblAvgResolution = new JLabel("N/A");

        kpiContainer.add(createKpiCard("Total Tickets", lblTotalCount, COLOR_TOTAL));
        kpiContainer.add(createKpiCard("Open", lblOpenCount, COLOR_OPEN));
        kpiContainer.add(createKpiCard("In Progress", lblInProgressCount, COLOR_IN_PROGRESS));
        kpiContainer.add(createKpiCard("Resolved", lblResolvedCount, COLOR_RESOLVED));
        kpiContainer.add(createKpiCard("Closed", lblClosedCount, COLOR_CLOSED));
        kpiContainer.add(createResolutionKpiCard("Avg Resolution", lblAvgResolution));

        panel.add(kpiContainer, BorderLayout.NORTH);

        // Center: Tabbed breakdown (Distribution Tables & Detailed Ticket Log)
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabbedPane.setBackground(Color.WHITE);

        tabbedPane.addTab("Category & Priority Distribution", createDistributionTab());
        tabbedPane.addTab("Detailed Ticket Records", createDetailedLogTab());

        panel.add(tabbedPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(BG_CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitle.setForeground(TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valueLabel.setForeground(accentColor);

        // Accent top bar
        JPanel bar = new JPanel();
        bar.setPreferredSize(new Dimension(0, 3));
        bar.setBackground(accentColor);

        card.add(bar, BorderLayout.NORTH);
        card.add(Box.createVerticalStrut(6), BorderLayout.CENTER);

        JPanel inner = new JPanel(new BorderLayout());
        inner.setOpaque(false);
        inner.add(lblTitle, BorderLayout.NORTH);
        inner.add(valueLabel, BorderLayout.CENTER);

        card.add(inner, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createResolutionKpiCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(BG_CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitle.setForeground(TEXT_MUTED);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        valueLabel.setForeground(new Color(13, 148, 136)); // Teal 600

        JLabel lblSub = new JLabel("<html><small style='color:#94a3b8;'>RESOLVED / CLOSED only</small></html>");

        JPanel bar = new JPanel();
        bar.setPreferredSize(new Dimension(0, 3));
        bar.setBackground(new Color(13, 148, 136));

        card.add(bar, BorderLayout.NORTH);

        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setOpaque(false);
        inner.setBorder(new EmptyBorder(6, 0, 0, 0));
        inner.add(lblTitle);
        inner.add(Box.createVerticalStrut(2));
        inner.add(valueLabel);
        inner.add(Box.createVerticalStrut(2));
        inner.add(lblSub);

        card.add(inner, BorderLayout.CENTER);
        return card;
    }

    private JPanel createDistributionTab() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 16, 0));
        panel.setBackground(BG_MAIN);
        panel.setBorder(new EmptyBorder(14, 0, 0, 0));

        // Left: Category Distribution Table
        JPanel catPanel = new JPanel(new BorderLayout());
        catPanel.setBackground(BG_CARD);
        catPanel.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        JLabel catHeader = new JLabel("  Tickets by Category");
        catHeader.setFont(new Font("Segoe UI", Font.BOLD, 13));
        catHeader.setForeground(TEXT_MAIN);
        catHeader.setPreferredSize(new Dimension(0, 36));
        catHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        catPanel.add(catHeader, BorderLayout.NORTH);

        String[] catCols = {"Category Name", "Tickets", "Share (%)"};
        categoryTableModel = new DefaultTableModel(catCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        categoryTable = new JTable(categoryTableModel);
        setupTableStyle(categoryTable);
        catPanel.add(new JScrollPane(categoryTable), BorderLayout.CENTER);

        // Right: Priority Distribution Table
        JPanel priPanel = new JPanel(new BorderLayout());
        priPanel.setBackground(BG_CARD);
        priPanel.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        JLabel priHeader = new JLabel("  Tickets by Priority");
        priHeader.setFont(new Font("Segoe UI", Font.BOLD, 13));
        priHeader.setForeground(TEXT_MAIN);
        priHeader.setPreferredSize(new Dimension(0, 36));
        priHeader.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
        priPanel.add(priHeader, BorderLayout.NORTH);

        String[] priCols = {"Priority Level", "Tickets", "Share (%)"};
        priorityTableModel = new DefaultTableModel(priCols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        priorityTable = new JTable(priorityTableModel);
        setupTableStyle(priorityTable);
        priPanel.add(new JScrollPane(priorityTable), BorderLayout.CENTER);

        panel.add(catPanel);
        panel.add(priPanel);

        return panel;
    }

    private JPanel createDetailedLogTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_CARD);
        panel.setBorder(new EmptyBorder(12, 0, 0, 0));

        String[] cols = {"Ticket #", "Subject", "Category", "Priority", "Status", "Student", "Assigned Staff", "Created Date", "Resolved Date"};
        ticketLogTableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };

        ticketLogTable = new JTable(ticketLogTableModel);
        setupTableStyle(ticketLogTable);

        ticketLogTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        ticketLogTable.getColumnModel().getColumn(1).setPreferredWidth(220);
        ticketLogTable.getColumnModel().getColumn(2).setPreferredWidth(130);
        ticketLogTable.getColumnModel().getColumn(3).setPreferredWidth(80);
        ticketLogTable.getColumnModel().getColumn(4).setPreferredWidth(90);
        ticketLogTable.getColumnModel().getColumn(5).setPreferredWidth(130);
        ticketLogTable.getColumnModel().getColumn(6).setPreferredWidth(130);
        ticketLogTable.getColumnModel().getColumn(7).setPreferredWidth(130);
        ticketLogTable.getColumnModel().getColumn(8).setPreferredWidth(130);

        panel.add(new JScrollPane(ticketLogTable), BorderLayout.CENTER);
        return panel;
    }

    private void setupTableStyle(JTable table) {
        table.setRowHeight(32);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(241, 245, 249));
        table.setFillsViewportHeight(true);

        JTableHeader th = table.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 12));
        th.setBackground(new Color(248, 250, 252));
        th.setForeground(new Color(71, 85, 105));
        th.setPreferredSize(new Dimension(0, 34));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean isSel, boolean hasFoc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, val, isSel, hasFoc, row, col);
                if (!isSel) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                }
                setForeground(TEXT_MAIN);
                return c;
            }
        });
    }

    private JPanel createLoadingView() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 80));
        panel.setBackground(BG_CARD);
        JLabel lbl = new JLabel("Calculating report statistics from MySQL database...");
        lbl.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        lbl.setForeground(TEXT_MUTED);
        panel.add(lbl);
        return panel;
    }

    private JPanel createErrorView() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(BG_CARD);
        panel.setBorder(new EmptyBorder(60, 20, 60, 20));

        JLabel title = new JLabel("Failed to Generate Reports");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(220, 38, 38));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        errorDetailLabel = new JLabel("Database query error occurred.");
        errorDetailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        errorDetailLabel.setForeground(TEXT_MUTED);
        errorDetailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(title);
        panel.add(Box.createVerticalStrut(6));
        panel.add(errorDetailLabel);
        return panel;
    }

    private JPanel createBottomPanel() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(12, 24, 12, 24)
        ));

        lblLogCount = new JLabel("Showing 0 records");
        lblLogCount.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblLogCount.setForeground(TEXT_MUTED);

        JLabel lblNotice = new JLabel("<html><small style='color:#64748b;'>Average Resolution Time is calculated across RESOLVED and CLOSED tickets using difference between creation and resolution timestamps. Unresolved tickets are strictly excluded.</small></html>");

        bottom.add(lblLogCount, BorderLayout.WEST);
        bottom.add(lblNotice, BorderLayout.EAST);
        return bottom;
    }

    private void applyPresetDateRange(int index) {
        LocalDate now = LocalDate.now();
        switch (index) {
            case 0 -> { // All Time
                txtStartDate.setText("");
                txtEndDate.setText("");
            }
            case 1 -> { // Today
                txtStartDate.setText(now.format(INPUT_DATE_FORMATTER));
                txtEndDate.setText(now.format(INPUT_DATE_FORMATTER));
            }
            case 2 -> { // Last 7 Days
                txtStartDate.setText(now.minusDays(7).format(INPUT_DATE_FORMATTER));
                txtEndDate.setText(now.format(INPUT_DATE_FORMATTER));
            }
            case 3 -> { // Last 30 Days
                txtStartDate.setText(now.minusDays(30).format(INPUT_DATE_FORMATTER));
                txtEndDate.setText(now.format(INPUT_DATE_FORMATTER));
            }
            case 4 -> { // This Month
                txtStartDate.setText(now.withDayOfMonth(1).format(INPUT_DATE_FORMATTER));
                txtEndDate.setText(now.format(INPUT_DATE_FORMATTER));
            }
            default -> {} // Custom, keep existing
        }
    }

    private void loadReportData() {
        LocalDate startDate = null;
        LocalDate endDate = null;

        String startStr = txtStartDate.getText().trim();
        String endStr = txtEndDate.getText().trim();

        try {
            if (!startStr.isEmpty()) {
                startDate = LocalDate.parse(startStr, INPUT_DATE_FORMATTER);
            }
            if (!endStr.isEmpty()) {
                endDate = LocalDate.parse(endStr, INPUT_DATE_FORMATTER);
            }
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Invalid date format. Please use YYYY-MM-DD (e.g. 2026-10-29).",
                    "Invalid Date Format",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            JOptionPane.showMessageDialog(this,
                    "Start date cannot be after end date.",
                    "Date Range Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        contentCardLayout.show(contentContainerPanel, "LOADING");

        final LocalDate fStart = startDate;
        final LocalDate fEnd = endDate;

        SwingWorker<ReportData, Void> worker = new SwingWorker<>() {
            @Override
            protected ReportData doInBackground() {
                return adminService.getReportData(fStart, fEnd);
            }

            @Override
            protected void done() {
                try {
                    currentReportData = get();
                    displayReportData(currentReportData);
                    contentCardLayout.show(contentContainerPanel, "DATA");
                } catch (Exception ex) {
                    contentCardLayout.show(contentContainerPanel, "ERROR");
                    String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    errorDetailLabel.setText("Database error: " + msg);
                }
            }
        };
        worker.execute();
    }

    private void displayReportData(ReportData data) {
        lblTotalCount.setText(String.valueOf(data.getTotalCount()));
        lblOpenCount.setText(String.valueOf(data.getOpenCount()));
        lblInProgressCount.setText(String.valueOf(data.getInProgressCount()));
        lblResolvedCount.setText(String.valueOf(data.getResolvedCount()));
        lblClosedCount.setText(String.valueOf(data.getClosedCount()));
        lblAvgResolution.setText(data.getFormattedAvgResolutionTime());

        // Update Category table
        categoryTableModel.setRowCount(0);
        int total = data.getTotalCount();
        for (Map.Entry<String, Integer> e : data.getCategoryDistribution().entrySet()) {
            double pct = total > 0 ? (e.getValue() * 100.0 / total) : 0.0;
            categoryTableModel.addRow(new Object[]{
                    e.getKey(),
                    e.getValue(),
                    String.format("%.1f%%", pct)
            });
        }

        // Update Priority table
        priorityTableModel.setRowCount(0);
        for (Map.Entry<Priority, Integer> e : data.getPriorityDistribution().entrySet()) {
            double pct = total > 0 ? (e.getValue() * 100.0 / total) : 0.0;
            priorityTableModel.addRow(new Object[]{
                    e.getKey().name(),
                    e.getValue(),
                    String.format("%.1f%%", pct)
            });
        }

        // Update Detailed Log table
        ticketLogTableModel.setRowCount(0);
        List<Ticket> tickets = data.getDetailedTickets();
        for (Ticket t : tickets) {
            String created = t.getCreatedAt() != null ? t.getCreatedAt().format(DATE_FORMATTER) : "-";
            String resolved = t.getResolvedAt() != null ? t.getResolvedAt().format(DATE_FORMATTER) : "-";
            String student = t.getStudentName() != null ? t.getStudentName() : "Student #" + t.getStudentId();
            String staff = t.getAssignedStaffName() != null ? t.getAssignedStaffName() : "(Unassigned)";

            ticketLogTableModel.addRow(new Object[]{
                    t.getTicketNumber(),
                    t.getSubject(),
                    t.getCategoryName() != null ? t.getCategoryName() : "General",
                    t.getPriority().name(),
                    t.getStatus().name(),
                    student,
                    staff,
                    created,
                    resolved
            });
        }

        lblLogCount.setText("Detailed log contains " + tickets.size() + " ticket(s)");
    }

    private void handleExportCsv() {
        if (currentReportData == null || currentReportData.getDetailedTickets().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No ticket data is currently loaded to export.",
                    "Export Notice",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Export Helpdesk Report to CSV");
        fileChooser.setSelectedFile(new File("helpdesk-report-" + LocalDate.now() + ".csv"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File targetFile = fileChooser.getSelectedFile();
        if (!targetFile.getName().toLowerCase().endsWith(".csv")) {
            targetFile = new File(targetFile.getAbsolutePath() + ".csv");
        }

        // Compile CSV Rows
        List<String[]> csvRows = new ArrayList<>();

        // Summary Header section
        csvRows.add(new String[]{"COLLEGE HELPDESK SYSTEM REPORT"});
        csvRows.add(new String[]{"Export Date", LocalDate.now().toString()});
        csvRows.add(new String[]{"Total Tickets", String.valueOf(currentReportData.getTotalCount())});
        csvRows.add(new String[]{"Open", String.valueOf(currentReportData.getOpenCount())});
        csvRows.add(new String[]{"In Progress", String.valueOf(currentReportData.getInProgressCount())});
        csvRows.add(new String[]{"Resolved", String.valueOf(currentReportData.getResolvedCount())});
        csvRows.add(new String[]{"Closed", String.valueOf(currentReportData.getClosedCount())});
        csvRows.add(new String[]{"Average Resolution Time", currentReportData.getFormattedAvgResolutionTime()});
        csvRows.add(new String[]{""}); // Blank separator

        // Data Table Header
        csvRows.add(new String[]{
                "Ticket Number",
                "Subject",
                "Category",
                "Priority",
                "Status",
                "Student Name",
                "Student Email",
                "Assigned Staff",
                "Created Date",
                "Resolved Date"
        });

        // Data Rows
        for (Ticket t : currentReportData.getDetailedTickets()) {
            String created = t.getCreatedAt() != null ? t.getCreatedAt().format(DATE_FORMATTER) : "";
            String resolved = t.getResolvedAt() != null ? t.getResolvedAt().format(DATE_FORMATTER) : "";

            csvRows.add(new String[]{
                    t.getTicketNumber(),
                    t.getSubject(),
                    t.getCategoryName() != null ? t.getCategoryName() : "General",
                    t.getPriority().name(),
                    t.getStatus().name(),
                    t.getStudentName() != null ? t.getStudentName() : "",
                    t.getStudentEmail() != null ? t.getStudentEmail() : "",
                    t.getAssignedStaffName() != null ? t.getAssignedStaffName() : "Unassigned",
                    created,
                    resolved
            });
        }

        try {
            CsvExportUtil.writeCsv(targetFile, csvRows);
            JOptionPane.showMessageDialog(this,
                    "Report exported successfully!\nFile: " + targetFile.getAbsolutePath(),
                    "Export Successful",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Failed to export CSV: " + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private JButton createStyledButton(String text, Color bg, Color fg, Color border) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new CompoundBorder(new LineBorder(border, 1, true), new EmptyBorder(7, 14, 7, 14)));
        return btn;
    }
}

