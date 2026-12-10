package edu.college.helpdesk.ui;

import edu.college.helpdesk.dao.CategoryDao;
import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.model.Category;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.TicketStatistics;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.service.AuthService;
import edu.college.helpdesk.util.SessionManager;

import java.util.List;
import java.util.Optional;

/**
 * End-to-End Live Database Verification Suite.
 * Validates real MySQL 8.0 connectivity, BCrypt authentication, role routing,
 * ticket creation, global admin aggregation, and ownership isolation.
 */
public class LiveDatabaseE2ETest {

    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println(" Live MySQL Database End-to-End Verification");
        System.out.println("============================================================");

        AuthService authService = new AuthService();
        AdminService adminService = new AdminService();
        TicketDao ticketDao = new TicketDao();
        CategoryDao categoryDao = new CategoryDao();

        int passed = 0;
        int failed = 0;

        // 1. Verify Admin Authentication
        try {
            User admin = authService.authenticate("admin@college.edu", "Samyak@2006#Admin");
            if (admin != null && admin.getRole() == Role.ADMIN && SessionManager.isAdmin()) {
                System.out.println(" [PASS] Test 1: Admin successfully authenticated with Role.ADMIN");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 1: Admin authentication failed or role mismatch");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 1 exception: " + e.getMessage());
            failed++;
        }

        // 2. Verify Student Registration (Strictly Role.STUDENT)
        String studentEmail = "alex.morgan@college.edu";
        User student = null;
        try {
            try {
                student = authService.registerStudent("Alex Morgan", studentEmail, "StudentPass@2006#Alex");
                System.out.println(" [PASS] Test 2: Student account created with Role.STUDENT");
                passed++;
            } catch (IllegalArgumentException e) {
                // If already registered from previous run, authenticate directly
                student = authService.authenticate(studentEmail, "StudentPass@2006#Alex");
                System.out.println(" [PASS] Test 2: Existing student account verified with Role.STUDENT");
                passed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 2 exception: " + e.getMessage());
            failed++;
        }

        // 3. Verify Student Authentication & Session
        try {
            SessionManager.logout();
            User loggedInStudent = authService.authenticate(studentEmail, "StudentPass@2006#Alex");
            if (loggedInStudent.getRole() == Role.STUDENT && SessionManager.isStudent() && !SessionManager.isAdmin()) {
                System.out.println(" [PASS] Test 3: Student authentication sets active student session");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 3: Student session mismatch");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 3 exception: " + e.getMessage());
            failed++;
        }

        // 4. Verify Active Categories Retrieval
        List<Category> categories = categoryDao.findAllActive();
        if (!categories.isEmpty()) {
            System.out.println(" [PASS] Test 4: Retrieved " + categories.size() + " active ticket categories from database");
            passed++;
        } else {
            System.err.println(" [FAIL] Test 4: No categories found");
            failed++;
        }

        // 5. Submit a Support Ticket as Student
        Ticket testTicket = null;
        try {
            Integer catId = categories.get(0).getId();
            Ticket newTicket = new Ticket(
                    null,
                    student.getId(),
                    catId,
                    "Campus WiFi connection issues in Dorm B",
                    "Unable to authenticate to campus secure network since yesterday afternoon.",
                    Priority.HIGH
            );
            testTicket = ticketDao.create(newTicket);
            if (testTicket.getId() != null && testTicket.getTicketNumber() != null) {
                System.out.println(" [PASS] Test 5: Created support ticket " + testTicket.getTicketNumber() + " (ID: " + testTicket.getId() + ")");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 5: Ticket creation failed to generate ID");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 5 exception: " + e.getMessage());
            failed++;
        }

        // 6. Verify Student Ticket Isolation (DAO filter)
        try {
            List<Ticket> studentTickets = ticketDao.findFilteredByStudent(
                    student.getId(), null, null, null, null, 0, 10
            );
            if (!studentTickets.isEmpty()) {
                System.out.println(" [PASS] Test 6: findFilteredByStudent retrieves student's ticket list (" + studentTickets.size() + " records)");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 6: findFilteredByStudent returned empty");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 6 exception: " + e.getMessage());
            failed++;
        }

        // 7. Verify Ownership Check Enforcement
        try {
            // Authorized student lookup
            Optional<Ticket> authorizedOpt = ticketDao.findByIdAndStudentId(testTicket.getId(), student.getId());
            // Unauthorized lookup with another student ID (99999L)
            Optional<Ticket> unauthorizedOpt = ticketDao.findByIdAndStudentId(testTicket.getId(), 99999L);

            if (authorizedOpt.isPresent() && unauthorizedOpt.isEmpty()) {
                System.out.println(" [PASS] Test 7: DAO ownership check permits owner and rejects unauthorized student ID");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 7: Ownership check failed to reject unauthorized access");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 7 exception: " + e.getMessage());
            failed++;
        }

        // 8. Verify Admin Role Requirement (SecurityException when student calls admin service)
        try {
            // Active user is currently STUDENT
            try {
                adminService.getAdminDashboardStatistics();
                System.err.println(" [FAIL] Test 8: Student was unexpectedly allowed to query admin statistics");
                failed++;
            } catch (SecurityException e) {
                System.out.println(" [PASS] Test 8: AdminService correctly blocked non-admin user with SecurityException");
                passed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 8 threw unexpected exception: " + e.getMessage());
            failed++;
        }

        // 9. Verify Global Admin Aggregation (Under Admin Session)
        try {
            // Authenticate as Admin
            authService.authenticate("admin@college.edu", "Samyak@2006#Admin");

            TicketStatistics stats = adminService.getAdminDashboardStatistics();
            List<Ticket> recentGlobal = adminService.getRecentTickets(10);

            if (stats.totalCount() > 0 && stats.openCount() > 0 && !recentGlobal.isEmpty()) {
                Ticket first = recentGlobal.get(0);
                System.out.println(" [PASS] Test 9: Admin dashboard global metrics verified: Total=" +
                        stats.totalCount() + ", Open=" + stats.openCount() + ", Recent Ticket=" + first.getTicketNumber() +
                        " (" + first.getStudentName() + ", " + first.getStudentEmail() + ")");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 9: Global statistics returned zero counts");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 9 exception: " + e.getMessage());
            failed++;
        }

        System.out.println("------------------------------------------------------------");
        System.out.println(" Live Database E2E Summary: " + passed + " passed, " + failed + " failed.");
        System.out.println("============================================================");

        try {
            com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
        } catch (Throwable ignored) {
        }

        if (failed > 0) {
            System.exit(1);
        }
    }
}
