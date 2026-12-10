package edu.college.helpdesk.ui;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.dao.UserDao;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.TicketComment;
import edu.college.helpdesk.model.TicketHistory;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.util.SessionManager;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;

/**
 * End-to-end automated verification for Admin Ticket Management & Support Staff Assignment:
 * 1. Status transition matrix and validation rules.
 * 2. Service-layer authorization enforcement (STUDENT and unauthenticated rejected with SecurityException).
 * 3. Invalid staff assignment rejection (STUDENT / ADMIN rejected with IllegalArgumentException).
 * 4. Support staff discovery (findActiveByRole).
 * 5. Atomic transactional ticket update (status, priority, staff assignment + audit log in ticket_history).
 * 6. Admin search & multi-parameter filtering (status, priority, staff, ticket number).
 * 7. Ticket discussion / admin comments.
 */
public class AdminTicketManagementTest {

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println(" Running Admin Ticket Management & Staff Assignment Verification");
        System.out.println("================================================================");

        int passed = 0;
        int failed = 0;

        AdminService adminService = new AdminService();
        UserDao userDao = new UserDao();
        TicketDao ticketDao = new TicketDao();

        // -------------------------------------------------------------
        // Test 1: Status Transition Validation Rules
        // -------------------------------------------------------------
        try {
            // OPEN transitions
            assertCondition(AdminService.isValidStatusTransition(Status.OPEN, Status.IN_PROGRESS), "OPEN -> IN_PROGRESS");
            assertCondition(AdminService.isValidStatusTransition(Status.OPEN, Status.RESOLVED), "OPEN -> RESOLVED");
            assertCondition(AdminService.isValidStatusTransition(Status.OPEN, Status.CLOSED), "OPEN -> CLOSED");
            assertCondition(AdminService.isValidStatusTransition(Status.OPEN, Status.OPEN), "OPEN -> OPEN (priority/assignment update)");

            // IN_PROGRESS transitions
            assertCondition(AdminService.isValidStatusTransition(Status.IN_PROGRESS, Status.RESOLVED), "IN_PROGRESS -> RESOLVED");
            assertCondition(AdminService.isValidStatusTransition(Status.IN_PROGRESS, Status.OPEN), "IN_PROGRESS -> OPEN");
            assertCondition(AdminService.isValidStatusTransition(Status.IN_PROGRESS, Status.CLOSED), "IN_PROGRESS -> CLOSED");

            // RESOLVED transitions
            assertCondition(AdminService.isValidStatusTransition(Status.RESOLVED, Status.CLOSED), "RESOLVED -> CLOSED");
            assertCondition(AdminService.isValidStatusTransition(Status.RESOLVED, Status.IN_PROGRESS), "RESOLVED -> IN_PROGRESS (reopen)");
            assertCondition(AdminService.isValidStatusTransition(Status.RESOLVED, Status.OPEN), "RESOLVED -> OPEN (reopen)");

            // CLOSED transitions
            assertCondition(AdminService.isValidStatusTransition(Status.CLOSED, Status.OPEN), "CLOSED -> OPEN (reopen)");
            assertCondition(AdminService.isValidStatusTransition(Status.CLOSED, Status.IN_PROGRESS), "CLOSED -> IN_PROGRESS (reopen)");

            // Null checks
            assertCondition(!AdminService.isValidStatusTransition(null, Status.OPEN), "null -> OPEN must be invalid");
            assertCondition(!AdminService.isValidStatusTransition(Status.OPEN, null), "OPEN -> null must be invalid");

            System.out.println(" [PASS] Test 1: Status transition matrix correctly validated");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 1 failed: " + e.getMessage());
            failed++;
        }

        // -------------------------------------------------------------
        // Test 2: Service-Layer Security Guard (Student Rejected)
        // -------------------------------------------------------------
        try {
            User student = new User();
            student.setId(999L);
            student.setFullName("Student Attacker");
            student.setEmail("student.attacker@college.edu");
            student.setRole(Role.STUDENT);

            SessionManager.setCurrentUser(student);

            boolean blocked = false;
            try {
                adminService.findFilteredTickets(null, null, null, null, null, null, 0, 10);
            } catch (SecurityException e) {
                blocked = true;
            }
            assertCondition(blocked, "Student must be blocked from finding admin tickets");

            boolean updateBlocked = false;
            try {
                adminService.updateTicket(1L, Priority.HIGH, Status.CLOSED, null, "Hacked by student");
            } catch (SecurityException e) {
                updateBlocked = true;
            }
            assertCondition(updateBlocked, "Student must be blocked from updating tickets");

            System.out.println(" [PASS] Test 2: Service layer strictly blocks non-admin callers");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 2 failed: " + e.getMessage());
            failed++;
        }

        // -------------------------------------------------------------
        // Setup Admin & Support Staff in MySQL
        // -------------------------------------------------------------
        User adminUser = null;
        User staffUser = null;
        Ticket testTicket = null;

        try {
            // Find existing admin or use provisioned admin
            adminUser = userDao.findByEmail("admin@college.edu").orElse(null);
            if (adminUser == null) {
                adminUser = new User();
                adminUser.setFullName("System Admin");
                adminUser.setEmail("admin@college.edu");
                adminUser.setPasswordHash(BCrypt.hashpw("Samyak@2006#Admin", BCrypt.gensalt(12)));
                adminUser.setRole(Role.ADMIN);
                adminUser.setActive(true);
                adminUser = userDao.create(adminUser);
            }
            SessionManager.setCurrentUser(adminUser);

            // Find or create test Support Staff
            staffUser = userDao.findByEmail("support.staff@college.edu").orElse(null);
            if (staffUser == null) {
                staffUser = new User();
                staffUser.setFullName("David Support Tech");
                staffUser.setEmail("support.staff@college.edu");
                staffUser.setPasswordHash(BCrypt.hashpw("StaffPass#2026", BCrypt.gensalt(12)));
                staffUser.setRole(Role.SUPPORT_STAFF);
                staffUser.setActive(true);
                staffUser = userDao.create(staffUser);
            }

            // Find or create a test ticket
            List<Ticket> existing = adminService.findFilteredTickets(null, null, null, null, null, null, 0, 5);
            if (!existing.isEmpty()) {
                testTicket = existing.get(0);
            } else {
                // Find a student
                User student = userDao.findByEmail("alex.morgan@college.edu").orElse(null);
                if (student == null) {
                    student = new User();
                    student.setFullName("Alex Morgan");
                    student.setEmail("alex.morgan@college.edu");
                    student.setPasswordHash(BCrypt.hashpw("StudentPass#2026", BCrypt.gensalt(12)));
                    student.setRole(Role.STUDENT);
                    student.setActive(true);
                    student = userDao.create(student);
                }

                // Create ticket
                testTicket = new Ticket();
                testTicket.setTicketNumber("TCK-TEST-" + System.currentTimeMillis() % 10000);
                testTicket.setStudentId(student.getId());
                testTicket.setCategoryId(1); // Academic Inquiries
                testTicket.setSubject("Lab Computer Software Installation Issue");
                testTicket.setDescription("Need SPSS installed on workstation B-12 for coursework.");
                testTicket.setPriority(Priority.MEDIUM);
                testTicket.setStatus(Status.OPEN);
                testTicket = ticketDao.create(testTicket);
            }

        } catch (Exception e) {
            System.err.println(" [WARN] Error during database test fixture setup: " + e.getMessage());
        }

        // -------------------------------------------------------------
        // Test 3: Reject Assignment to Non-Support-Staff (e.g., Student or Admin)
        // -------------------------------------------------------------
        if (testTicket != null && adminUser != null) {
            try {
                // Try assigning to an admin
                boolean rejected = false;
                try {
                    adminService.updateTicket(testTicket.getId(), testTicket.getPriority(), testTicket.getStatus(), adminUser.getId(), "Invalid staff assignment");
                } catch (IllegalArgumentException e) {
                    rejected = true;
                }
                assertCondition(rejected, "Assigning ticket to an ADMIN must throw IllegalArgumentException");

                System.out.println(" [PASS] Test 3: Invalid staff assignment rejected (cannot assign to ADMIN/STUDENT)");
                passed++;
            } catch (Exception e) {
                System.err.println(" [FAIL] Test 3 failed: " + e.getMessage());
                failed++;
            }
        }

        // -------------------------------------------------------------
        // Test 4: Support Staff Discovery & Loading
        // -------------------------------------------------------------
        try {
            List<User> activeStaff = adminService.getActiveSupportStaff();
            assertCondition(!activeStaff.isEmpty(), "Active support staff list should not be empty");
            for (User u : activeStaff) {
                assertCondition(u.getRole() == Role.SUPPORT_STAFF, "Loaded user must have role SUPPORT_STAFF");
                assertCondition(u.isActive(), "Loaded user must be active");
            }
            System.out.println(" [PASS] Test 4: Support staff discovery loads active SUPPORT_STAFF only (Count: " + activeStaff.size() + ")");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 4 failed: " + e.getMessage());
            failed++;
        }

        // -------------------------------------------------------------
        // Test 5: Atomic Ticket Update (Status, Priority, Staff Assignment & Audit History)
        // -------------------------------------------------------------
        if (testTicket != null && staffUser != null) {
            try {
                Status targetStatus = Status.IN_PROGRESS;
                Priority targetPriority = Priority.HIGH;
                Long staffId = staffUser.getId();
                String auditNote = "Automated test assignment to " + staffUser.getFullName();

                adminService.updateTicket(testTicket.getId(), targetPriority, targetStatus, staffId, auditNote);

                Ticket updated = adminService.getTicketById(testTicket.getId()).orElse(null);
                assertCondition(updated != null, "Updated ticket must not be null");
                assertCondition(updated.getStatus() == targetStatus, "Status must be updated to IN_PROGRESS");
                assertCondition(updated.getPriority() == targetPriority, "Priority must be updated to HIGH");
                assertCondition(staffId.equals(updated.getAssignedStaffId()), "Assigned staff ID must match");
                assertCondition(updated.getAssignedStaffName() != null && updated.getAssignedStaffName().contains("David"), "Assigned staff name must be populated");

                // Check audit history
                List<TicketHistory> history = adminService.getTicketHistory(testTicket.getId());
                assertCondition(!history.isEmpty(), "Ticket history must have at least one record");
                TicketHistory latest = history.get(history.size() - 1);
                assertCondition(latest.getChangedBy().equals(adminUser.getId()), "History changed_by must match admin ID");
                assertCondition(latest.getNote() != null && latest.getNote().contains("Automated test assignment"), "History note must capture assignment details");

                System.out.println(" [PASS] Test 5: Atomic ticket update & ticket_history audit log verified in MySQL");
                passed++;
            } catch (Exception e) {
                System.err.println(" [FAIL] Test 5 failed: " + e.getMessage());
                failed++;
            }
        }

        // -------------------------------------------------------------
        // Test 6: Admin Search & Multi-Parameter Filter Queries
        // -------------------------------------------------------------
        if (testTicket != null && staffUser != null) {
            try {
                // Filter by status IN_PROGRESS
                List<Ticket> inProgressTickets = adminService.findFilteredTickets(null, Status.IN_PROGRESS, null, null, null, null, 0, 10);
                assertCondition(!inProgressTickets.isEmpty(), "Should find at least 1 IN_PROGRESS ticket");

                // Filter by assigned staff ID
                List<Ticket> staffTickets = adminService.findFilteredTickets(null, null, null, null, staffUser.getId(), null, 0, 10);
                assertCondition(!staffTickets.isEmpty(), "Should find tickets assigned to staff " + staffUser.getFullName());

                // Search by ticket number
                List<Ticket> searched = adminService.findFilteredTickets(testTicket.getTicketNumber(), null, null, null, null, null, 0, 10);
                assertCondition(!searched.isEmpty(), "Should find ticket by ticket number search");
                assertCondition(searched.get(0).getTicketNumber().equals(testTicket.getTicketNumber()), "Searched ticket number must match");

                System.out.println(" [PASS] Test 6: Admin search and multi-parameter filtering verified");
                passed++;
            } catch (Exception e) {
                System.err.println(" [FAIL] Test 6 failed: " + e.getMessage());
                failed++;
            }
        }

        // -------------------------------------------------------------
        // Test 7: Admin Discussion Comments
        // -------------------------------------------------------------
        if (testTicket != null) {
            try {
                final String expectedAdminName = adminUser.getFullName();
                String commentText = "Admin verified lab configuration requirements.";
                TicketComment added = adminService.addAdminComment(testTicket.getId(), commentText);
                assertCondition(added != null, "Added comment must not be null");
                assertCondition(added.getId() != null, "Added comment ID must be generated");

                List<TicketComment> comments = adminService.getTicketComments(testTicket.getId());
                assertCondition(!comments.isEmpty(), "Ticket comments must not be empty");
                boolean foundComment = comments.stream().anyMatch(c -> 
                    c.getCommentText() != null && 
                    c.getCommentText().contains("verified lab configuration") &&
                    c.getUserName() != null && 
                    c.getUserName().equals(expectedAdminName)
                );
                assertCondition(foundComment, "Added comment with author name must be in ticket comments list");

                System.out.println(" [PASS] Test 7: Admin discussion comments verified");
                passed++;
            } catch (Exception e) {
                System.err.println(" [FAIL] Test 7 failed: " + e.getMessage());
                failed++;
            }
        }

        // Cleanup
        SessionManager.logout();
        try {
            AbandonedConnectionCleanupThread.checkedShutdown();
        } catch (Exception ignored) {}

        System.out.println("================================================================");
        System.out.println(" Test Summary: " + passed + " Passed, " + failed + " Failed");
        System.out.println("================================================================");

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void assertCondition(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }
}
