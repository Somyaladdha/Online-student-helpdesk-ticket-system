package edu.college.helpdesk.ui;

import edu.college.helpdesk.dao.CategoryDao;
import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.model.Category;
import edu.college.helpdesk.model.Priority;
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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/**
 * Modern Swing form allowing authenticated students to submit new support tickets.
 * Loads categories from the database, enforces validation, and delegates creation to TicketDao.
 */
public class CreateTicketFrame extends JFrame {

    // Palette matching StudentDashboardFrame
    private static final Color BG_MAIN = new Color(248, 250, 252);          // Slate 50
    private static final Color BG_CARD = Color.WHITE;
    private static final Color TEXT_MAIN = new Color(15, 23, 42);           // Slate 900
    private static final Color TEXT_MUTED = new Color(100, 116, 139);       // Slate 500
    private static final Color BORDER_COLOR = new Color(226, 232, 240);     // Slate 200
    private static final Color PRIMARY_BLUE = new Color(37, 99, 235);       // Blue 600
    private static final Color PRIMARY_BLUE_HOVER = new Color(29, 78, 216); // Blue 700
    private static final Color ERROR_RED = new Color(220, 38, 38);          // Red 600

    private static final int MAX_SUBJECT_LENGTH = 200;
    private static final int MIN_SUBJECT_LENGTH = 5;
    private static final int MAX_DESC_LENGTH = 4000;
    private static final int MIN_DESC_LENGTH = 10;

    private final TicketDao ticketDao;
    private final CategoryDao categoryDao;
    private final StudentDashboardFrame parentDashboard;

    // Form inputs
    private JTextField txtSubject;
    private JComboBox<Category> cmbCategory;
    private JComboBox<Priority> cmbPriority;
    private JTextArea txtDescription;
    private JLabel lblCharCount;
    private JLabel lblStatusMessage;
    private JButton btnSubmit;
    private JButton btnReset;
    private JButton btnBack;

    public CreateTicketFrame() {
        this(null);
    }

    public CreateTicketFrame(StudentDashboardFrame parentDashboard) {
        this.parentDashboard = parentDashboard;
        this.ticketDao = new TicketDao();
        this.categoryDao = new CategoryDao();

        initUI();
        loadCategories();
    }

    private void initUI() {
        setTitle("Create New Ticket - Online Student Helpdesk");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(840, 680));
        setMinimumSize(new Dimension(720, 580));

        JPanel rootPane = new JPanel(new BorderLayout());
        rootPane.setBackground(BG_MAIN);

        // Header Panel
        rootPane.add(createHeaderPanel(), BorderLayout.NORTH);

        // Form Container Panel
        rootPane.add(createFormPanel(), BorderLayout.CENTER);

        // Bottom Action Panel
        rootPane.add(createBottomPanel(), BorderLayout.SOUTH);

        setContentPane(rootPane);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(20, 28, 20, 28)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel titleLabel = new JLabel("Submit a Support Ticket");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(TEXT_MAIN);

        JLabel subtitleLabel = new JLabel("Fill out the details below. Our campus support team will assist you.");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitleLabel.setForeground(TEXT_MUTED);

        titleBox.add(titleLabel);
        titleBox.add(Box.createVerticalStrut(4));
        titleBox.add(subtitleLabel);

        // Back button on header right
        btnBack = new JButton("<- Back to Dashboard");
        btnBack.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnBack.setForeground(TEXT_MAIN);
        btnBack.setBackground(Color.WHITE);
        btnBack.setFocusPainted(false);
        btnBack.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(8, 16, 8, 16)
        ));
        btnBack.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnBack.addActionListener(e -> navigateBack());

        header.add(titleBox, BorderLayout.WEST);
        header.add(btnBack, BorderLayout.EAST);

        return header;
    }

    private JPanel createFormPanel() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(24, 28, 12, 28));

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(BG_CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(24, 28, 24, 28)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int row = 0;

        // 1. Authenticated Student Badge (Read-only, security enforcement)
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        String studentName = SessionManager.getCurrentUserName();
        Long studentId = SessionManager.getCurrentUserId();
        JLabel lblStudentBadge = new JLabel(
                "Submitting as Authenticated Student: " + studentName + (studentId != null ? " (ID: #" + studentId + ")" : "")
        );
        lblStudentBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblStudentBadge.setForeground(new Color(2, 132, 199)); // Sky 600
        lblStudentBadge.setBorder(new CompoundBorder(
                new LineBorder(new Color(186, 230, 253), 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        card.add(lblStudentBadge, gbc);

        // 2. Subject
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        card.add(createFieldLabel("Ticket Subject *", "Brief summary of the issue (e.g. Wi-Fi connection issue in Library)"), gbc);

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        txtSubject = new JTextField();
        txtSubject.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtSubject.setPreferredSize(new Dimension(0, 38));
        txtSubject.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        card.add(txtSubject, gbc);

        // 3. Category & Priority Row
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        gbc.gridy = row;
        card.add(createFieldLabel("Category *", "Select relevant department"), gbc);

        gbc.gridx = 1;
        gbc.gridy = row++;
        card.add(createFieldLabel("Priority *", "Select urgency level"), gbc);

        gbc.gridx = 0;
        gbc.gridy = row;
        cmbCategory = new JComboBox<>();
        cmbCategory.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cmbCategory.setPreferredSize(new Dimension(0, 38));
        cmbCategory.setBackground(Color.WHITE);
        card.add(cmbCategory, gbc);

        gbc.gridx = 1;
        gbc.gridy = row++;
        cmbPriority = new JComboBox<>(Priority.values());
        cmbPriority.setSelectedItem(Priority.MEDIUM);
        cmbPriority.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cmbPriority.setPreferredSize(new Dimension(0, 38));
        cmbPriority.setBackground(Color.WHITE);
        card.add(cmbPriority, gbc);

        // 4. Description
        gbc.gridwidth = 2;
        gbc.gridx = 0;
        gbc.gridy = row++;
        card.add(createFieldLabel("Detailed Description *", "Explain the inquiry or problem thoroughly"), gbc);

        gbc.gridx = 0;
        gbc.gridy = row++;
        txtDescription = new JTextArea(7, 40);
        txtDescription.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setBorder(new EmptyBorder(8, 8, 8, 8));

        JScrollPane descScroll = new JScrollPane(txtDescription);
        descScroll.setBorder(new LineBorder(BORDER_COLOR, 1, true));
        descScroll.setPreferredSize(new Dimension(0, 160));
        card.add(descScroll, gbc);

        // Character counter
        gbc.gridx = 0;
        gbc.gridy = row++;
        lblCharCount = new JLabel("0 / " + MAX_DESC_LENGTH + " characters", SwingConstants.RIGHT);
        lblCharCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCharCount.setForeground(TEXT_MUTED);
        card.add(lblCharCount, gbc);

        // Wire character counter
        txtDescription.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateCharCount();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateCharCount();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateCharCount();
            }
        });

        wrapper.add(card, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createBottomPanel() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(6, 28, 24, 28));

        lblStatusMessage = new JLabel("");
        lblStatusMessage.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel buttonBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        buttonBox.setOpaque(false);

        btnReset = new JButton("Clear Form");
        btnReset.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnReset.setForeground(TEXT_MAIN);
        btnReset.setBackground(Color.WHITE);
        btnReset.setFocusPainted(false);
        btnReset.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(9, 18, 9, 18)
        ));
        btnReset.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnReset.addActionListener(e -> resetForm());

        btnSubmit = new JButton("Submit Ticket");
        btnSubmit.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnSubmit.setForeground(Color.WHITE);
        btnSubmit.setBackground(PRIMARY_BLUE);
        btnSubmit.setFocusPainted(false);
        btnSubmit.setBorder(new CompoundBorder(
                new LineBorder(PRIMARY_BLUE_HOVER, 1, true),
                new EmptyBorder(9, 24, 9, 24)
        ));
        btnSubmit.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSubmit.addActionListener(e -> handleSubmitTicket());

        buttonBox.add(btnReset);
        buttonBox.add(btnSubmit);

        bottom.add(lblStatusMessage, BorderLayout.WEST);
        bottom.add(buttonBox, BorderLayout.EAST);

        return bottom;
    }

    private JPanel createFieldLabel(String labelText, String hintText) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setForeground(TEXT_MAIN);

        JLabel hint = new JLabel(hintText);
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hint.setForeground(TEXT_MUTED);

        panel.add(label);
        panel.add(Box.createVerticalStrut(2));
        panel.add(hint);
        return panel;
    }

    private void updateCharCount() {
        int length = txtDescription.getText().length();
        lblCharCount.setText(length + " / " + MAX_DESC_LENGTH + " characters");
        if (length > MAX_DESC_LENGTH) {
            lblCharCount.setForeground(ERROR_RED);
        } else {
            lblCharCount.setForeground(TEXT_MUTED);
        }
    }

    /**
     * Loads active categories from MySQL database asynchronously.
     */
    private void loadCategories() {
        cmbCategory.removeAllItems();
        lblStatusMessage.setText("Loading categories from database...");
        lblStatusMessage.setForeground(TEXT_MUTED);

        SwingWorker<List<Category>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Category> doInBackground() {
                return categoryDao.findAllActive();
            }

            @Override
            protected void done() {
                try {
                    List<Category> categories = get();
                    if (categories.isEmpty()) {
                        lblStatusMessage.setText("Warning: No active categories found in database.");
                        lblStatusMessage.setForeground(new Color(217, 119, 6)); // Amber
                    } else {
                        for (Category c : categories) {
                            cmbCategory.addItem(c);
                        }
                        lblStatusMessage.setText("");
                    }
                } catch (Exception ex) {
                    lblStatusMessage.setText("Error loading categories. Check MySQL connection.");
                    lblStatusMessage.setForeground(ERROR_RED);
                }
            }
        };

        worker.execute();
    }

    /**
     * Validates form inputs and submits ticket via TicketDao asynchronously.
     */
    private void handleSubmitTicket() {
        Long studentId = SessionManager.getCurrentUserId();

        if (studentId == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "No authenticated student session found.\nPlease log in before submitting tickets.",
                    "Authentication Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        // 1. Validate Subject
        String subject = txtSubject.getText() != null ? txtSubject.getText().trim() : "";
        if (subject.isBlank()) {
            showValidationError("Ticket Subject is required. Please provide a clear subject line.");
            txtSubject.requestFocus();
            return;
        }
        if (subject.length() < MIN_SUBJECT_LENGTH) {
            showValidationError("Subject is too short. Please provide at least " + MIN_SUBJECT_LENGTH + " characters.");
            txtSubject.requestFocus();
            return;
        }
        if (subject.length() > MAX_SUBJECT_LENGTH) {
            showValidationError("Subject exceeds maximum length of " + MAX_SUBJECT_LENGTH + " characters.");
            txtSubject.requestFocus();
            return;
        }

        // 2. Validate Category
        Category selectedCategory = (Category) cmbCategory.getSelectedItem();
        if (selectedCategory == null || selectedCategory.getId() == null) {
            showValidationError("Please select a valid ticket category.");
            cmbCategory.requestFocus();
            return;
        }

        // 3. Validate Priority
        Priority selectedPriority = (Priority) cmbPriority.getSelectedItem();
        if (selectedPriority == null) {
            selectedPriority = Priority.MEDIUM;
        }

        // 4. Validate Description
        String description = txtDescription.getText() != null ? txtDescription.getText().trim() : "";
        if (description.isBlank()) {
            showValidationError("Ticket Description is required. Please provide details about your inquiry.");
            txtDescription.requestFocus();
            return;
        }
        if (description.length() < MIN_DESC_LENGTH) {
            showValidationError("Description is too brief. Please provide at least " + MIN_DESC_LENGTH + " characters.");
            txtDescription.requestFocus();
            return;
        }
        if (description.length() > MAX_DESC_LENGTH) {
            showValidationError("Description exceeds maximum allowed length of " + MAX_DESC_LENGTH + " characters.");
            txtDescription.requestFocus();
            return;
        }

        // Prepare Ticket entity (ticket_number will be auto-generated server-side)
        Ticket ticket = new Ticket();
        ticket.setStudentId(studentId);
        ticket.setCategoryId(selectedCategory.getId());
        ticket.setSubject(subject);
        ticket.setDescription(description);
        ticket.setPriority(selectedPriority);
        ticket.setAssignedStaffId(null); // Assigned staff is initially null

        // Execute submission outside EDT
        setFormEnabled(false);
        lblStatusMessage.setText("Submitting ticket to database...");
        lblStatusMessage.setForeground(PRIMARY_BLUE);

        SwingWorker<Ticket, Void> submitWorker = new SwingWorker<>() {
            @Override
            protected Ticket doInBackground() {
                return ticketDao.create(ticket);
            }

            @Override
            protected void done() {
                setFormEnabled(true);
                try {
                    Ticket created = get();

                    // Show success confirmation
                    JOptionPane.showMessageDialog(
                            CreateTicketFrame.this,
                            "Ticket Submitted Successfully!\n\n" +
                            "Ticket Number: " + created.getTicketNumber() + "\n" +
                            "Subject: " + created.getSubject() + "\n" +
                            "Priority: " + created.getPriority() + "\n" +
                            "Status: " + created.getStatus() + "\n\n" +
                            "Our support staff has been notified. You can track its progress on your dashboard.",
                            "Submission Successful",
                            JOptionPane.INFORMATION_MESSAGE
                    );

                    resetForm();

                    // Refresh parent dashboard if open
                    if (parentDashboard != null) {
                        parentDashboard.loadDashboardData();
                        parentDashboard.toFront();
                        dispose();
                    } else {
                        lblStatusMessage.setText("Ticket " + created.getTicketNumber() + " submitted successfully.");
                        lblStatusMessage.setForeground(new Color(16, 185, 129)); // Green
                    }
                } catch (Exception ex) {
                    String errorMsg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(
                            CreateTicketFrame.this,
                            "Failed to submit ticket:\n" + errorMsg + "\n\nYour entered text has been preserved so you can retry.",
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                    lblStatusMessage.setText("Submission failed. You may retry.");
                    lblStatusMessage.setForeground(ERROR_RED);
                }
            }
        };

        submitWorker.execute();
    }

    private void showValidationError(String message) {
        lblStatusMessage.setText(message);
        lblStatusMessage.setForeground(ERROR_RED);
        JOptionPane.showMessageDialog(this, message, "Validation Warning", JOptionPane.WARNING_MESSAGE);
    }

    private void setFormEnabled(boolean enabled) {
        txtSubject.setEnabled(enabled);
        cmbCategory.setEnabled(enabled);
        cmbPriority.setEnabled(enabled);
        txtDescription.setEnabled(enabled);
        btnSubmit.setEnabled(enabled);
        btnReset.setEnabled(enabled);
        btnBack.setEnabled(enabled);
        setCursor(enabled ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
    }

    private void resetForm() {
        txtSubject.setText("");
        txtDescription.setText("");
        if (cmbPriority.getItemCount() > 0) {
            cmbPriority.setSelectedItem(Priority.MEDIUM);
        }
        if (cmbCategory.getItemCount() > 0) {
            cmbCategory.setSelectedIndex(0);
        }
        lblStatusMessage.setText("");
        updateCharCount();
    }

    private void navigateBack() {
        if (parentDashboard != null) {
            parentDashboard.setVisible(true);
            parentDashboard.toFront();
        } else {
            new StudentDashboardFrame().setVisible(true);
        }
        dispose();
    }
}
