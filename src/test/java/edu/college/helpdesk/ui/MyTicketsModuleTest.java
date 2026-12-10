package edu.college.helpdesk.ui;

import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.util.SessionManager;

import java.util.List;
import java.util.Optional;

/**
 * Headless programmatic verification of the My Tickets module logic:
 * - Null safety and authentication verification
 * - Ownership check enforcement in TicketDao
 * - Parameter validation and filter sanitization
 * - Session handling and isolation
 */
public class MyTicketsModuleTest {

    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println(" Running My Tickets Automated Logic & Security Tests");
        System.out.println("============================================================");

        int passed = 0;
        int failed = 0;

        TicketDao ticketDao = new TicketDao();

        // Test 1: Null student ID protection in findFilteredByStudent
        try {
            List<Ticket> result = ticketDao.findFilteredByStudent(null, "search", Status.OPEN, 1, Priority.HIGH, 0, 10);
            if (result.isEmpty()) {
                System.out.println(" [PASS] Test 1: findFilteredByStudent gracefully rejects null studentId");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 1: findFilteredByStudent returned non-empty list for null studentId");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 1 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 2: Null student ID protection in countFilteredByStudent
        try {
            int count = ticketDao.countFilteredByStudent(null, "search", Status.OPEN, 1, Priority.HIGH);
            if (count == 0) {
                System.out.println(" [PASS] Test 2: countFilteredByStudent returns 0 for null studentId");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 2: countFilteredByStudent returned non-zero for null studentId");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 2 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 3: Null ID / student ID protection in findByIdAndStudentId
        try {
            Optional<Ticket> opt1 = ticketDao.findByIdAndStudentId(null, 1L);
            Optional<Ticket> opt2 = ticketDao.findByIdAndStudentId(10L, null);
            Optional<Ticket> opt3 = ticketDao.findByIdAndStudentId(null, null);

            if (opt1.isEmpty() && opt2.isEmpty() && opt3.isEmpty()) {
                System.out.println(" [PASS] Test 3: findByIdAndStudentId returns empty Optional for null parameters");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 3: findByIdAndStudentId failed to return empty for null parameters");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 3 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 4: Null / blank ticket number protection in findByTicketNumberAndStudentId
        try {
            Optional<Ticket> opt1 = ticketDao.findByTicketNumberAndStudentId(null, 1L);
            Optional<Ticket> opt2 = ticketDao.findByTicketNumberAndStudentId("   ", 1L);
            Optional<Ticket> opt3 = ticketDao.findByTicketNumberAndStudentId("HD-20261028-0001", null);

            if (opt1.isEmpty() && opt2.isEmpty() && opt3.isEmpty()) {
                System.out.println(" [PASS] Test 4: findByTicketNumberAndStudentId returns empty Optional for blank/null inputs");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 4: findByTicketNumberAndStudentId failed to return empty for blank/null inputs");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 4 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 5: SessionManager user context and role verification
        try {
            SessionManager.logout();
            if (SessionManager.getCurrentUserId() == null && !SessionManager.isLoggedIn()) {
                User student = new User();
                student.setId(42L);
                student.setFullName("Taylor Swift");
                student.setEmail("taylor@college.edu");
                student.setRole(Role.STUDENT);

                SessionManager.setCurrentUser(student);

                if (SessionManager.getCurrentUserId() == 42L &&
                    "Taylor Swift".equals(SessionManager.getCurrentUserName()) &&
                    SessionManager.isStudent() &&
                    !SessionManager.isAdmin()) {

                    System.out.println(" [PASS] Test 5: SessionManager accurately handles authenticated student session");
                    passed++;
                } else {
                    System.err.println(" [FAIL] Test 5: SessionManager data mismatch");
                    failed++;
                }
            } else {
                System.err.println(" [FAIL] Test 5: SessionManager logout did not clear user");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 5 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 6: MyTicketsFrame StatusItem and PriorityItem display strings
        try {
            MyTicketsFrame.StatusItem statusItem = new MyTicketsFrame.StatusItem(Status.IN_PROGRESS, "In Progress");
            MyTicketsFrame.PriorityItem priorityItem = new MyTicketsFrame.PriorityItem(Priority.HIGH, "High");

            if ("In Progress".equals(statusItem.toString()) && "High".equals(priorityItem.toString())) {
                System.out.println(" [PASS] Test 6: Filter UI combo items display clean user-friendly labels");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 6: Combo item toString mismatch");
                failed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 6 threw exception: " + e.getMessage());
            failed++;
        }

        System.out.println("------------------------------------------------------------");
        System.out.println(" Test Summary: " + passed + " passed, " + failed + " failed.");
        System.out.println("============================================================");

        if (failed > 0) {
            System.exit(1);
        }
    }
}

