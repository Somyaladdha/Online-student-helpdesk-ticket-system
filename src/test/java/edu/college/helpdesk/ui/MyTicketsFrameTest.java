package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.SessionManager;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Diagnostic runner to test MyTicketsFrame under authenticated student session.
 */
public class MyTicketsFrameTest {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            // Set up test student session (Student ID: 1L)
            User testStudent = new User();
            testStudent.setId(1L);
            testStudent.setFullName("Alex Morgan");
            testStudent.setEmail("alex.morgan@college.edu");
            testStudent.setRole(Role.STUDENT);

            SessionManager.setCurrentUser(testStudent);

            System.out.println("============================================================");
            System.out.println(" Starting MyTicketsFrame UI Diagnostic Test");
            System.out.println(" Student Name : " + SessionManager.getCurrentUserName());
            System.out.println(" Student ID   : " + SessionManager.getCurrentUserId());
            System.out.println(" Role         : " + SessionManager.getCurrentUser().getRole());
            System.out.println("============================================================");

            MyTicketsFrame frame = new MyTicketsFrame();
            frame.setVisible(true);
        });
    }
}

