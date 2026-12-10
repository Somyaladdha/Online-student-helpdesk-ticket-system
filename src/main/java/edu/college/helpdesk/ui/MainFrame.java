package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.AdminProvisioningUtil;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Main application window for the Online Student Helpdesk Ticket System.
 * Serves as the landing view and navigation portal.
 */
public class MainFrame extends JFrame {

    private JButton btnLogin;
    private JButton btnRegister;
    private JButton btnAdminSetup;

    public MainFrame() {
        initUI();
    }

    private void initUI() {
        setTitle("Online Student Helpdesk Ticket System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(800, 520));
        setMinimumSize(new Dimension(640, 440));

        JPanel contentPane = new JPanel(new BorderLayout());
        contentPane.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        contentPane.setBackground(new Color(245, 247, 250));

        JPanel centerPanel = new JPanel(new BorderLayout(0, 16));
        centerPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("Online Student Helpdesk Ticket System", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(new Color(33, 37, 41));

        JLabel subtitleLabel = new JLabel(
                "College Student Support & Service Desk Portal",
                SwingConstants.CENTER
        );
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        subtitleLabel.setForeground(new Color(108, 117, 125));

        JPanel headerBox = new JPanel(new BorderLayout(0, 6));
        headerBox.setOpaque(false);
        headerBox.add(titleLabel, BorderLayout.CENTER);
        headerBox.add(subtitleLabel, BorderLayout.SOUTH);

        centerPanel.add(headerBox, BorderLayout.NORTH);

        // Action Buttons Panel
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 20));
        actionPanel.setOpaque(false);

        btnLogin = new WelcomeButton("Sign In / Login", true);
        btnLogin.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        btnRegister = new WelcomeButton("Register Student", false);
        btnRegister.addActionListener(e -> {
            new RegisterFrame().setVisible(true);
            dispose();
        });

        btnAdminSetup = new WelcomeButton("Admin Setup Utility", false);
        btnAdminSetup.addActionListener(e -> AdminProvisioningUtil.runGuiSetup());

        actionPanel.add(btnLogin);
        actionPanel.add(btnRegister);
        actionPanel.add(btnAdminSetup);
        centerPanel.add(actionPanel, BorderLayout.CENTER);

        contentPane.add(centerPanel, BorderLayout.CENTER);

        setContentPane(contentPane);
        pack();
        setLocationRelativeTo(null);
    }

    public JButton getBtnLogin() {
        return btnLogin;
    }

    public JButton getBtnRegister() {
        return btnRegister;
    }

    public JButton getBtnAdminSetup() {
        return btnAdminSetup;
    }

    /**
     * Custom styled button designed specifically for the welcome screen to ensure:
     * 1. Reliable custom painting across all Look and Feels (including WindowsLookAndFeel).
     * 2. High-contrast, crystal-clear text in all states (normal, hover, pressed, focused, disabled).
     * 3. Antialiased rendering with smooth rounded corners (border radius).
     * 4. Subtle background color transition on hover with instant restore on exit.
     * 5. Prominent, accessible focus indicator for keyboard navigation (Tab/Shift+Tab).
     * 6. Seamless keyboard activation via both Space and Enter keys.
     * 7. Fully consistent dimensions, font, padding, and border radius across all buttons.
     */
    public static class WelcomeButton extends JButton {
        private final boolean primary;

        // Background colors
        private final Color normalBg;
        private final Color hoverBg;
        private final Color pressedBg;
        private final Color disabledBg;

        // Foreground colors
        private final Color normalFg;
        private final Color hoverFg;
        private final Color pressedFg;
        private final Color disabledFg;

        // Border colors
        private final Color normalBorder;
        private final Color hoverBorder;
        private final Color pressedBorder;
        private final Color disabledBorder;

        // Focus ring color
        private final Color focusRingColor;

        // Border corner radius
        private final int cornerRadius = 8;

        public WelcomeButton(String text, boolean primary) {
            super(text);
            this.primary = primary;

            if (primary) {
                // Primary Blue styling (Sign In / Login)
                this.normalBg = new Color(37, 99, 235);    // Blue 600 (#2563EB)
                this.hoverBg = new Color(29, 78, 216);     // Blue 700 (#1D4ED8)
                this.pressedBg = new Color(30, 64, 175);   // Blue 800 (#1E40AF)
                this.disabledBg = new Color(226, 232, 240);// Slate 200

                this.normalFg = Color.WHITE;
                this.hoverFg = Color.WHITE;
                this.pressedFg = Color.WHITE;
                this.disabledFg = new Color(148, 163, 184); // Slate 400

                this.normalBorder = new Color(29, 78, 216); // Blue 700
                this.hoverBorder = new Color(30, 64, 175);  // Blue 800
                this.pressedBorder = new Color(30, 58, 138);// Blue 900
                this.disabledBorder = new Color(203, 213, 225); // Slate 300

                this.focusRingColor = new Color(147, 197, 253); // Blue 300
            } else {
                // Secondary Clean Light styling (Register Student, Admin Setup Utility)
                this.normalBg = Color.WHITE;
                this.hoverBg = new Color(241, 245, 249);    // Slate 100 (#F1F5F9)
                this.pressedBg = new Color(226, 232, 240);  // Slate 200 (#E2E8F0)
                this.disabledBg = new Color(248, 250, 252); // Slate 50

                this.normalFg = new Color(15, 23, 42);      // Slate 900 (#0F172A)
                this.hoverFg = new Color(15, 23, 42);       // Slate 900 (never turns white on light bg!)
                this.pressedFg = new Color(15, 23, 42);     // Slate 900
                this.disabledFg = new Color(148, 163, 184); // Slate 400

                this.normalBorder = new Color(203, 213, 225); // Slate 300 (#CBD5E1)
                this.hoverBorder = new Color(148, 163, 184);  // Slate 400 (#94A3B8)
                this.pressedBorder = new Color(100, 116, 139);// Slate 500
                this.disabledBorder = new Color(226, 232, 240); // Slate 200

                this.focusRingColor = new Color(37, 99, 235); // Blue 600
            }

            // Uniform font and dimension specifications
            setFont(new Font("Segoe UI", Font.BOLD, 14));
            Dimension uniformSize = new Dimension(195, 42);
            setPreferredSize(uniformSize);
            setMinimumSize(uniformSize);
            setMaximumSize(uniformSize);

            // Configure Swing component flags for custom painted button
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            setRolloverEnabled(true);
            setContentAreaFilled(false);
            setOpaque(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(10, 20, 10, 20));

            // Set initial colors
            setBackground(this.normalBg);
            setForeground(this.normalFg);

            // Listeners to ensure instant repaint on mouse and focus state changes
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    repaint();
                }
            });

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });

            getModel().addChangeListener(e -> repaint());

            // Support keyboard activation with Enter key in addition to standard Space key
            getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "enterPressed");
            getActionMap().put("enterPressed", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    doClick();
                }
            });
        }

        public boolean isPrimary() {
            return primary;
        }

        public Color getCurrentBackground() {
            ButtonModel model = getModel();
            if (!isEnabled()) {
                return disabledBg;
            }
            if (model.isArmed() && model.isPressed()) {
                return pressedBg;
            }
            if (model.isRollover()) {
                return hoverBg;
            }
            return normalBg;
        }

        public Color getCurrentForeground() {
            ButtonModel model = getModel();
            if (!isEnabled()) {
                return disabledFg;
            }
            if (model.isArmed() && model.isPressed()) {
                return pressedFg;
            }
            if (model.isRollover()) {
                return hoverFg;
            }
            return normalFg;
        }

        public Color getCurrentBorder() {
            ButtonModel model = getModel();
            if (!isEnabled()) {
                return disabledBorder;
            }
            if (model.isArmed() && model.isPressed()) {
                return pressedBorder;
            }
            if (model.isRollover()) {
                return hoverBorder;
            }
            return normalBorder;
        }

        @Override
        public void updateUI() {
            super.updateUI();
            setContentAreaFilled(false);
            setOpaque(false);
            setBorderPainted(false);
            setFocusPainted(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                int w = getWidth();
                int h = getHeight();

                ButtonModel model = getModel();
                boolean enabled = isEnabled();
                boolean pressed = model.isArmed() && model.isPressed();
                boolean focused = hasFocus() && enabled;

                Color bg = getCurrentBackground();
                Color fg = getCurrentForeground();
                Color border = getCurrentBorder();

                // 1. Draw smooth rounded background
                g2.setColor(bg);
                g2.fillRoundRect(1, 1, w - 2, h - 2, cornerRadius, cornerRadius);

                // 2. Draw outer border
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(1, 1, w - 2, h - 2, cornerRadius, cornerRadius);

                // 3. Draw accessible focus ring
                if (focused) {
                    g2.setColor(focusRingColor);
                    g2.setStroke(new BasicStroke(2.0f));
                    if (primary) {
                        g2.drawRoundRect(3, 3, w - 7, h - 7, Math.max(2, cornerRadius - 4), Math.max(2, cornerRadius - 4));
                    } else {
                        g2.drawRoundRect(2, 2, w - 5, h - 5, Math.max(2, cornerRadius - 2), Math.max(2, cornerRadius - 2));
                    }
                }

                // 4. Draw button label with perfect centering
                g2.setFont(getFont());
                g2.setColor(fg);
                FontMetrics fm = g2.getFontMetrics();
                String text = getText();
                if (text != null && !text.isEmpty()) {
                    int textWidth = fm.stringWidth(text);
                    int textHeight = fm.getAscent();
                    int tx = (w - textWidth) / 2;
                    int ty = (h - fm.getHeight()) / 2 + textHeight;
                    if (pressed) {
                        ty += 1; // Subtle tactile press shift
                    }
                    g2.drawString(text, tx, ty);
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
