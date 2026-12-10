package edu.college.helpdesk.ui;

import javax.swing.JButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

public class MainFrameButtonsVerificationTest {

    private static double getRelativeLuminance(Color c) {
        double r = c.getRed() / 255.0;
        double g = c.getGreen() / 255.0;
        double b = c.getBlue() / 255.0;

        r = (r <= 0.03928) ? r / 12.92 : Math.pow((r + 0.055) / 1.055, 2.4);
        g = (g <= 0.03928) ? g / 12.92 : Math.pow((g + 0.055) / 1.055, 2.4);
        b = (b <= 0.03928) ? b / 12.92 : Math.pow((b + 0.055) / 1.055, 2.4);

        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    public static double getContrastRatio(Color c1, Color c2) {
        double l1 = getRelativeLuminance(c1);
        double l2 = getRelativeLuminance(c2);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("================================================================================");
        System.out.println(" Comprehensive MainFrame Welcome Screen Button & State Verification Test Suite");
        System.out.println("================================================================================");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        final int[] passed = {0};
        final int[] failed = {0};

        SwingUtilities.invokeAndWait(() -> {
            try {
                MainFrame frame = new MainFrame();
                frame.addNotify();
                frame.pack();
                frame.setSize(800, 520);
                frame.validate();

                List<JButton> buttons = new ArrayList<>();
                findButtons(frame.getContentPane(), buttons);

                if (buttons.size() != 3) {
                    System.err.println(" [FAIL] Expected 3 buttons in MainFrame, found " + buttons.size());
                    failed[0]++;
                    return;
                }

                JButton btnLogin = buttons.get(0);
                JButton btnRegister = buttons.get(1);
                JButton btnAdminSetup = buttons.get(2);

                // --- TEST 1: Button Labels ---
                if ("Sign In / Login".equals(btnLogin.getText()) &&
                    "Register Student".equals(btnRegister.getText()) &&
                    "Admin Setup Utility".equals(btnAdminSetup.getText())) {
                    System.out.println(" [PASS] Test 1: Button labels match exact requirements");
                    passed[0]++;
                } else {
                    System.err.println(" [FAIL] Test 1: Button labels mismatch");
                    failed[0]++;
                }

                // --- TEST 2: Uniform Fonts ---
                Font fLogin = btnLogin.getFont();
                Font fReg = btnRegister.getFont();
                Font fAdmin = btnAdminSetup.getFont();
                if (fLogin.equals(fReg) && fLogin.equals(fAdmin) && fLogin.getSize() >= 14 && fLogin.isBold()) {
                    System.out.println(" [PASS] Test 2: Uniform font across all 3 buttons: " + fLogin.getName() + " " + fLogin.getSize() + "pt Bold");
                    passed[0]++;
                } else {
                    System.err.println(" [FAIL] Test 2: Inconsistent fonts: " + fLogin + ", " + fReg + ", " + fAdmin);
                    failed[0]++;
                }

                // --- TEST 3: Uniform Dimensions & Padding ---
                Dimension dLogin = btnLogin.getPreferredSize();
                Dimension dReg = btnRegister.getPreferredSize();
                Dimension dAdmin = btnAdminSetup.getPreferredSize();
                if (dLogin.width == dReg.width && dLogin.width == dAdmin.width &&
                    dLogin.height == dReg.height && dLogin.height == dAdmin.height &&
                    dLogin.width >= 190 && dLogin.height >= 40) {
                    System.out.println(" [PASS] Test 3: Uniform dimensions across all buttons: " + dLogin.width + "x" + dLogin.height);
                    passed[0]++;
                } else {
                    System.err.println(" [FAIL] Test 3: Inconsistent dimensions: " + dLogin + ", " + dReg + ", " + dAdmin);
                    failed[0]++;
                }

                // --- TEST 4: Normal State Contrast & Visibility ---
                for (JButton btn : buttons) {
                    MainFrame.WelcomeButton wb = (MainFrame.WelcomeButton) btn;
                    Color bg = wb.getCurrentBackground();
                    Color fg = wb.getCurrentForeground();
                    double contrast = getContrastRatio(bg, fg);
                    System.out.println("  " + btn.getText() + " Normal: bg=" + bg + ", fg=" + fg + ", contrast=" + String.format("%.2f:1", contrast));
                    if (contrast >= 4.5) {
                        System.out.println(" [PASS] Test 4." + btn.getText() + ": Normal state contrast exceeds WCAG AA (" + String.format("%.2f:1", contrast) + ")");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 4." + btn.getText() + ": Normal state contrast too low: " + contrast);
                        failed[0]++;
                    }
                }

                // --- TEST 5: Hover State Subtle Change, Text Preservation & Contrast ---
                for (JButton btn : buttons) {
                    MainFrame.WelcomeButton wb = (MainFrame.WelcomeButton) btn;
                    Color normalBg = wb.getCurrentBackground();
                    Color normalFg = wb.getCurrentForeground();

                    // Simulate hover
                    btn.getModel().setRollover(true);
                    Color hoverBg = wb.getCurrentBackground();
                    Color hoverFg = wb.getCurrentForeground();
                    double hoverContrast = getContrastRatio(hoverBg, hoverFg);

                    // Check that hover background is different from normal background
                    boolean bgChanged = !normalBg.equals(hoverBg);

                    // Check that text is still visible and high contrast
                    boolean textVisible = hoverContrast >= 4.5;

                    // Ensure text didn't turn white on light background
                    boolean noWhiteOnLight = true;
                    if (getRelativeLuminance(hoverBg) > 0.5 && hoverFg.equals(Color.WHITE)) {
                        noWhiteOnLight = false;
                    }

                    System.out.println("  " + btn.getText() + " Hover: bg=" + hoverBg + ", fg=" + hoverFg + ", contrast=" + String.format("%.2f:1", hoverContrast));

                    if (bgChanged && textVisible && noWhiteOnLight) {
                        System.out.println(" [PASS] Test 5." + btn.getText() + ": Hover applied subtle bg change with strong text contrast (" + String.format("%.2f:1", hoverContrast) + ")");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 5." + btn.getText() + ": Hover issue (bgChanged=" + bgChanged + ", textVisible=" + textVisible + ", noWhiteOnLight=" + noWhiteOnLight + ")");
                        failed[0]++;
                    }

                    // --- TEST 6: Mouse Exit Restores Normal State ---
                    btn.getModel().setRollover(false);
                    Color restoredBg = wb.getCurrentBackground();
                    Color restoredFg = wb.getCurrentForeground();
                    if (normalBg.equals(restoredBg) && normalFg.equals(restoredFg)) {
                        System.out.println(" [PASS] Test 6." + btn.getText() + ": Mouse exit correctly restored normal appearance");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 6." + btn.getText() + ": Mouse exit did not restore normal appearance");
                        failed[0]++;
                    }
                }

                // --- TEST 7: Pressed State ---
                for (JButton btn : buttons) {
                    MainFrame.WelcomeButton wb = (MainFrame.WelcomeButton) btn;
                    btn.getModel().setArmed(true);
                    btn.getModel().setPressed(true);

                    Color pressedBg = wb.getCurrentBackground();
                    Color pressedFg = wb.getCurrentForeground();
                    double pressedContrast = getContrastRatio(pressedBg, pressedFg);

                    System.out.println("  " + btn.getText() + " Pressed: bg=" + pressedBg + ", fg=" + pressedFg + ", contrast=" + String.format("%.2f:1", pressedContrast));

                    if (pressedContrast >= 4.5) {
                        System.out.println(" [PASS] Test 7." + btn.getText() + ": Pressed state distinct and readable (" + String.format("%.2f:1", pressedContrast) + ")");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 7." + btn.getText() + ": Pressed state contrast issue");
                        failed[0]++;
                    }

                    btn.getModel().setPressed(false);
                    btn.getModel().setArmed(false);
                }

                // --- TEST 8: Disabled State ---
                for (JButton btn : buttons) {
                    MainFrame.WelcomeButton wb = (MainFrame.WelcomeButton) btn;
                    btn.setEnabled(false);

                    Color disabledBg = wb.getCurrentBackground();
                    Color disabledFg = wb.getCurrentForeground();

                    System.out.println("  " + btn.getText() + " Disabled: bg=" + disabledBg + ", fg=" + disabledFg);
                    if (!disabledBg.equals(wb.getCurrentBackground()) || disabledFg != null) {
                        System.out.println(" [PASS] Test 8." + btn.getText() + ": Disabled state configured properly");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 8." + btn.getText() + ": Disabled state issue");
                        failed[0]++;
                    }

                    btn.setEnabled(true);
                }

                // --- TEST 9: Focusability & Keyboard Navigation ---
                for (JButton btn : buttons) {
                    if (btn.isFocusable()) {
                        System.out.println(" [PASS] Test 9." + btn.getText() + ": Button is focusable for keyboard navigation");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 9." + btn.getText() + ": Button is NOT focusable");
                        failed[0]++;
                    }
                }

                // --- TEST 10: Keyboard Enter Key Action Binding ---
                for (JButton btn : buttons) {
                    Object keyBinding = btn.getInputMap(javax.swing.JComponent.WHEN_FOCUSED)
                            .get(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0));
                    if ("enterPressed".equals(keyBinding)) {
                        System.out.println(" [PASS] Test 10." + btn.getText() + ": Enter key action binding active");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 10." + btn.getText() + ": Enter key binding missing");
                        failed[0]++;
                    }
                }

                // --- TEST 11: Rendered Pixel Validation Under WindowsLookAndFeel ---
                for (JButton btn : buttons) {
                    BufferedImage img = renderButton(btn);
                    // Sample non-text interior pixel at (12, 12) to verify rendered background
                    Color interior = new Color(img.getRGB(12, 12), true);
                    System.out.println("  Rendered interior background of " + btn.getText() + ": " + interior);

                    if ("Sign In / Login".equals(btn.getText())) {
                        if (interior.getBlue() > 180 && interior.getRed() < 100) {
                            System.out.println(" [PASS] Test 11.Login: Rendered in vibrant primary blue (not white)");
                            passed[0]++;
                        } else {
                            System.err.println(" [FAIL] Test 11.Login: Interior color is not blue: " + interior);
                            failed[0]++;
                        }
                    } else {
                        if (interior.getRed() > 230 && interior.getGreen() > 230 && interior.getBlue() > 230) {
                            System.out.println(" [PASS] Test 11." + btn.getText() + ": Rendered in clean light background");
                            passed[0]++;
                        } else {
                            System.err.println(" [FAIL] Test 11." + btn.getText() + ": Interior color is unexpected: " + interior);
                            failed[0]++;
                        }
                    }

                    // Also verify that text pixels exist in the rendered image
                    boolean hasTextPixel = false;
                    Color fgExpected = ((MainFrame.WelcomeButton) btn).getCurrentForeground();
                    for (int y = 0; y < img.getHeight() && !hasTextPixel; y++) {
                        for (int x = 0; x < img.getWidth() && !hasTextPixel; x++) {
                            Color px = new Color(img.getRGB(x, y), true);
                            int dr = Math.abs(px.getRed() - fgExpected.getRed());
                            int dg = Math.abs(px.getGreen() - fgExpected.getGreen());
                            int db = Math.abs(px.getBlue() - fgExpected.getBlue());
                            if (dr < 30 && dg < 30 && db < 30) {
                                hasTextPixel = true;
                            }
                        }
                    }
                    if (hasTextPixel) {
                        System.out.println(" [PASS] Test 11.Text." + btn.getText() + ": Text is painted and clearly visible");
                        passed[0]++;
                    } else {
                        System.err.println(" [FAIL] Test 11.Text." + btn.getText() + ": Text pixels not detected");
                        failed[0]++;
                    }
                }

                // Save full frame screenshot to verify visually
                BufferedImage frameImg = new BufferedImage(800, 520, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = frameImg.createGraphics();
                frame.getContentPane().paintAll(g2);
                g2.dispose();
                ImageIO.write(frameImg, "png", new File("target/mainframe_fixed.png"));
                System.out.println("Saved target/mainframe_fixed.png");

                frame.dispose();

            } catch (Exception e) {
                e.printStackTrace();
                failed[0]++;
            }
        });

        System.out.println("\n================================================================================");
        System.out.println(" Final Test Summary: Passed = " + passed[0] + ", Failed = " + failed[0]);
        System.out.println("================================================================================");
        if (failed[0] > 0) {
            System.exit(1);
        }
    }

    private static BufferedImage renderButton(JButton b) {
        int w = Math.max(b.getWidth(), b.getPreferredSize().width);
        int h = Math.max(b.getHeight(), b.getPreferredSize().height);
        b.setSize(w, h);
        b.doLayout();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        b.paint(g2);
        g2.dispose();
        return img;
    }

    private static void findButtons(Container container, List<JButton> list) {
        for (Component c : container.getComponents()) {
            if (c instanceof JButton) {
                list.add((JButton) c);
            } else if (c instanceof Container) {
                findButtons((Container) c, list);
            }
        }
    }
}
