package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Diagnostic runner to test StudentDashboardFrame under various student session states.
 */
public class StudentDashboardTest {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            // Test Case: Authenticated Student (ID: 1L)
            User testStudent = new User();
            testStudent.setId(1L);
            testStudent.setFullName("Alex Morgan");
            testStudent.setEmail("alex.morgan@college.edu");
            testStudent.setRole(Role.STUDENT);

            // Populate SessionManager before opening dashboard
            SessionManager.setCurrentUser(testStudent);

            System.out.println("============================================================");
            System.out.println(" Starting Student Dashboard UI Test");
            System.out.println(" Active Session: " + SessionManager.getCurrentUserName() + " (ID: " + SessionManager.getCurrentUserId() + ")");
            System.out.println(" Role          : " + SessionManager.getCurrentUser().getRole());
            System.out.println("============================================================");

            StudentDashboardFrame dashboard = new StudentDashboardFrame();
            dashboard.setVisible(true);
        });
    }
}
