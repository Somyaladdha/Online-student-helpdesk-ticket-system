package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Diagnostic test harness for CreateTicketFrame.
 * Sets up a mock student session and displays the Create Ticket module.
 */
public class CreateTicketFrameTest {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            // Establish authenticated student session
            User testStudent = new User();
            testStudent.setId(1L);
            testStudent.setFullName("Alex Morgan");
            testStudent.setEmail("alex.morgan@college.edu");
            testStudent.setRole(Role.STUDENT);

            SessionManager.setCurrentUser(testStudent);

            System.out.println("============================================================");
            System.out.println(" Starting CreateTicketFrame UI Test");
            System.out.println(" Authenticated Student: " + SessionManager.getCurrentUserName());
            System.out.println(" Student ID           : #" + SessionManager.getCurrentUserId());
            System.out.println(" Role                 : " + SessionManager.getCurrentUser().getRole());
            System.out.println("============================================================");

            CreateTicketFrame frame = new CreateTicketFrame();
            frame.setVisible(true);
        });
    }
}
