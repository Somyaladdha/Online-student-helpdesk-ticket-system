package edu.college.helpdesk.ui;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import edu.college.helpdesk.dao.CategoryDao;
import edu.college.helpdesk.dao.FeedbackDao;
import edu.college.helpdesk.dao.TicketDao;
import edu.college.helpdesk.dao.UserDao;
import edu.college.helpdesk.model.Category;
import edu.college.helpdesk.model.Feedback;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.Status;
import edu.college.helpdesk.model.Ticket;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.service.AuthService;
import edu.college.helpdesk.service.StudentService;
import edu.college.helpdesk.util.SessionManager;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;
import java.util.Optional;

/**
 * End-to-End Automated Verification Test Suite for:
 * 1. Category Management (Add, Edit, Prevent Duplicates, Toggle Status, Deletion Block when tickets exist)
 * 2. Support Staff Management (Secure Provisioning, Complexity Check, BCrypt Hashing, Admin Protection)
 * 3. Student Feedback (Ownership Check, Ticket Status Guard, Rating Bounds, Duplicate Rejection, Admin List)
 */
public class AdminModulesAndFeedbackTest {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println(" Running Verification: Categories, Staff Provisioning & Feedback");
        System.out.println("====================================================================");

        int passed = 0;
        int failed = 0;

        AdminService adminService = new AdminService();
        StudentService studentService = new StudentService();
        UserDao userDao = new UserDao();
        CategoryDao categoryDao = new CategoryDao();
        TicketDao ticketDao = new TicketDao();
        FeedbackDao feedbackDao = new FeedbackDao();

        // -------------------------------------------------------------
        // Setup: Admin & Student Sessions
        // -------------------------------------------------------------
        User adminUser = null;
        User studentUser = null;

        try {
            adminUser = userDao.findByEmail("admin@college.edu").orElse(null);
            if (adminUser == null) {
                adminUser = new User();
                adminUser.setFullName("System Administrator");
                adminUser.setEmail("admin@college.edu");
                adminUser.setPasswordHash(BCrypt.hashpw("Samyak@2006#Admin", BCrypt.gensalt(12)));
                adminUser.setRole(Role.ADMIN);
                adminUser.setActive(true);
                adminUser = userDao.create(adminUser);
            }

            studentUser = userDao.findByEmail("alex.morgan@college.edu").orElse(null);
            if (studentUser == null) {
                studentUser = new User();
                studentUser.setFullName("Alex Morgan");
                studentUser.setEmail("alex.morgan@college.edu");
                studentUser.setPasswordHash(BCrypt.hashpw("StudentPass#2026", BCrypt.gensalt(12)));
                studentUser.setRole(Role.STUDENT);
                studentUser.setActive(true);
                studentUser = userDao.create(studentUser);
            }
        } catch (Exception e) {
            System.err.println("Setup warning: " + e.getMessage());
        }

        // =============================================================
        // TASK A: CATEGORY MANAGEMENT TESTS
        // =============================================================
        try {
            SessionManager.setCurrentUser(adminUser);

            // Test 1: Add new Category & Persistence
            String testCatName = "Campus Transit & Parking - " + System.currentTimeMillis() % 10000;
            Category createdCat = adminService.createCategory(testCatName, "Shuttle services and vehicle passes", true);
            assertCondition(createdCat != null && createdCat.getId() != null, "Category must be created with generated ID");
            assertCondition(createdCat.isActive(), "Category must be active by default");

            // Test 2: Prevent Duplicate Category Name
            boolean duplicateBlocked = false;
            try {
                adminService.createCategory(testCatName, "Duplicate description", true);
            } catch (IllegalArgumentException e) {
                duplicateBlocked = true;
            }
            assertCondition(duplicateBlocked, "Duplicate category name must be rejected with IllegalArgumentException");

            // Test 3: Edit Category
            String updatedDesc = "Updated parking and shuttle description";
            adminService.updateCategory(createdCat.getId(), testCatName, updatedDesc, true);
            Category reloaded = categoryDao.findById(createdCat.getId()).orElse(null);
            assertCondition(reloaded != null && updatedDesc.equals(reloaded.getDescription()), "Category description must update");

            // Test 4: Toggle Active Status (Deactivate & Activate)
            adminService.toggleCategoryStatus(createdCat.getId(), false);
            Category deactivated = categoryDao.findById(createdCat.getId()).orElse(null);
            assertCondition(deactivated != null && !deactivated.isActive(), "Category must be deactivated");

            adminService.toggleCategoryStatus(createdCat.getId(), true);
            Category reactivated = categoryDao.findById(createdCat.getId()).orElse(null);
            assertCondition(reactivated != null && reactivated.isActive(), "Category must be reactivated");

            // Test 5: Prevent Deleting Category when referenced by Tickets (Prefer Deactivation)
            // Academic Inquiries (ID: 1) has existing tickets
            boolean deleteBlocked = false;
            try {
                adminService.deleteCategory(1);
            } catch (IllegalStateException e) {
                deleteBlocked = true;
            }
            assertCondition(deleteBlocked, "Deleting category with existing tickets must throw IllegalStateException");

            System.out.println(" [PASS] Test A: Category Management (Add, Edit, Prevent Duplicates, Toggle Status, Integrity Deletion Block)");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test A failed: " + e.getMessage());
            failed++;
        }

        // =============================================================
        // TASK B: SUPPORT STAFF MANAGEMENT TESTS
        // =============================================================
        User provisionedStaff = null;
        try {
            SessionManager.setCurrentUser(adminUser);

            // Test 6: Weak Password Rejection
            boolean weakPassBlocked = false;
            try {
                adminService.provisionStaff("Test Staff", "weak.staff@college.edu", "weak123");
            } catch (IllegalArgumentException e) {
                weakPassBlocked = true;
            }
            assertCondition(weakPassBlocked, "Weak staff password must be rejected");

            // Test 7: Secure Staff Provisioning with BCrypt Hash
            String staffEmail = "support.marcus" + (System.currentTimeMillis() % 10000) + "@college.edu";
            provisionedStaff = adminService.provisionStaff("Marcus Support Engineer", staffEmail, "MarcusPass#2026");
            assertCondition(provisionedStaff != null && provisionedStaff.getId() != null, "Staff account must be provisioned");
            assertCondition(provisionedStaff.getRole() == Role.SUPPORT_STAFF, "Role must be SUPPORT_STAFF");
            assertCondition(provisionedStaff.isActive(), "Staff must be active");
            assertCondition(!provisionedStaff.getPasswordHash().equals("MarcusPass#2026"), "Password must never be stored in plaintext");
            assertCondition(BCrypt.checkpw("MarcusPass#2026", provisionedStaff.getPasswordHash()), "BCrypt hash must verify against password");

            // Test 8: Edit Staff Profile
            String updatedName = "Marcus S. Senior Engineer";
            adminService.updateStaffProfile(provisionedStaff.getId(), updatedName, provisionedStaff.getEmail());
            User staffReloaded = userDao.findById(provisionedStaff.getId()).orElse(null);
            assertCondition(staffReloaded != null && updatedName.equals(staffReloaded.getFullName()), "Staff name must be updated");

            // Test 9: Reset Staff Password
            adminService.resetStaffPassword(provisionedStaff.getId(), "NewMarcusPass#2026");
            User passUpdated = userDao.findById(provisionedStaff.getId()).orElse(null);
            assertCondition(passUpdated != null && BCrypt.checkpw("NewMarcusPass#2026", passUpdated.getPasswordHash()), "New password hash must verify");

            // Test 10: Toggle Staff Status
            adminService.toggleUserStatus(provisionedStaff.getId(), false);
            User staffDeactivated = userDao.findById(provisionedStaff.getId()).orElse(null);
            assertCondition(staffDeactivated != null && !staffDeactivated.isActive(), "Staff account must be deactivated");

            adminService.toggleUserStatus(provisionedStaff.getId(), true);
            User staffReactivated = userDao.findById(provisionedStaff.getId()).orElse(null);
            assertCondition(staffReactivated != null && staffReactivated.isActive(), "Staff account must be reactivated");

            // Test 11: Security Constraint: Prevent deactivating the only active Administrator
            // If countActiveAdmins == 1, deactivating adminUser must throw IllegalStateException
            if (userDao.countActiveAdmins() == 1) {
                boolean adminDeactivationBlocked = false;
                try {
                    adminService.toggleUserStatus(adminUser.getId(), false);
                } catch (IllegalStateException e) {
                    adminDeactivationBlocked = true;
                }
                assertCondition(adminDeactivationBlocked, "Deactivating only active admin must throw IllegalStateException");
            }

            System.out.println(" [PASS] Test B: Support Staff Management (Provisioning, Complexity, BCrypt, Profile Edit, Admin Safeguard)");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test B failed: " + e.getMessage());
            failed++;
        }

        // =============================================================
        // TASK C: STUDENT FEEDBACK TESTS
        // =============================================================
        try {
            // Setup a test ticket owned by Alex Morgan with status OPEN
            Ticket openTicket = new Ticket();
            openTicket.setTicketNumber("TCK-FB-OPEN-" + System.currentTimeMillis() % 10000);
            openTicket.setStudentId(studentUser.getId());
            openTicket.setCategoryId(1);
            openTicket.setSubject("Dormitory Wifi Connectivity Inquiry");
            openTicket.setDescription("Experiencing intermittent wifi disconnects in dorm room 302.");
            openTicket.setPriority(Priority.LOW);
            openTicket.setStatus(Status.OPEN);
            openTicket = ticketDao.create(openTicket);

            // Test 12: Block feedback on OPEN ticket
            SessionManager.setCurrentUser(studentUser);
            boolean openTicketFeedbackBlocked = false;
            try {
                studentService.submitFeedback(openTicket.getId(), 5, "Great service!");
            } catch (IllegalStateException e) {
                openTicketFeedbackBlocked = true;
            }
            assertCondition(openTicketFeedbackBlocked, "Feedback on OPEN ticket must be blocked with IllegalStateException");

            // Setup a RESOLVED ticket owned by Alex Morgan
            Ticket resolvedTicket = new Ticket();
            resolvedTicket.setTicketNumber("TCK-FB-RES-" + System.currentTimeMillis() % 10000);
            resolvedTicket.setStudentId(studentUser.getId());
            resolvedTicket.setCategoryId(1);
            resolvedTicket.setSubject("Resolved Library Access Card Reset");
            resolvedTicket.setDescription("Library card barcode was unreadable.");
            resolvedTicket.setPriority(Priority.MEDIUM);
            resolvedTicket.setStatus(Status.RESOLVED);
            resolvedTicket = ticketDao.create(resolvedTicket);

            // Test 13: Reject Invalid Ratings (Bounds checking: < 1 or > 5)
            boolean invalidRatingBlocked = false;
            try {
                studentService.submitFeedback(resolvedTicket.getId(), 6, "Exceeded rating");
            } catch (IllegalArgumentException e) {
                invalidRatingBlocked = true;
            }
            assertCondition(invalidRatingBlocked, "Rating > 5 must be rejected");

            boolean zeroRatingBlocked = false;
            try {
                studentService.submitFeedback(resolvedTicket.getId(), 0, "Zero rating");
            } catch (IllegalArgumentException e) {
                zeroRatingBlocked = true;
            }
            assertCondition(zeroRatingBlocked, "Rating < 1 must be rejected");

            // Test 14: Reject Comments exceeding 1000 characters
            String oversizedComment = "A".repeat(1001);
            boolean oversizedCommentBlocked = false;
            try {
                studentService.submitFeedback(resolvedTicket.getId(), 5, oversizedComment);
            } catch (IllegalArgumentException e) {
                oversizedCommentBlocked = true;
            }
            assertCondition(oversizedCommentBlocked, "Comments > 1000 chars must be rejected");

            // Test 15: Ownership Protection: Other student cannot submit feedback
            User studentAttacker = new User();
            studentAttacker.setId(998L);
            studentAttacker.setFullName("Eve Attacker");
            studentAttacker.setEmail("eve.attacker@college.edu");
            studentAttacker.setRole(Role.STUDENT);
            SessionManager.setCurrentUser(studentAttacker);

            boolean unauthorizedFeedbackBlocked = false;
            try {
                studentService.submitFeedback(resolvedTicket.getId(), 5, "Unauthorized feedback submission");
            } catch (SecurityException e) {
                unauthorizedFeedbackBlocked = true;
            }
            assertCondition(unauthorizedFeedbackBlocked, "Unauthorized student cannot submit feedback for another student's ticket");

            // Test 16: Legitimate Feedback Submission
            SessionManager.setCurrentUser(studentUser);
            Feedback submittedFb = studentService.submitFeedback(
                    resolvedTicket.getId(),
                    5,
                    "Excellent resolution! Replaced my library card in under 10 minutes."
            );
            assertCondition(submittedFb != null && submittedFb.getId() != null, "Feedback must be saved with generated ID");
            assertCondition(submittedFb.getRating() == 5, "Rating must be 5");

            // Test 17: Duplicate Feedback Rejection (Constraint Enforcement)
            boolean duplicateFeedbackBlocked = false;
            try {
                studentService.submitFeedback(resolvedTicket.getId(), 4, "Duplicate feedback attempt");
            } catch (IllegalStateException e) {
                duplicateFeedbackBlocked = true;
            }
            assertCondition(duplicateFeedbackBlocked, "Duplicate feedback on same ticket must be rejected");

            // Test 18: Admin Feedback List View & Access Control
            // Student cannot view admin feedback list
            boolean studentAccessBlocked = false;
            try {
                adminService.getAllFeedback(null, null);
            } catch (SecurityException e) {
                studentAccessBlocked = true;
            }
            assertCondition(studentAccessBlocked, "Student must be blocked from admin feedback list");

            // Admin can view feedback list
            SessionManager.setCurrentUser(adminUser);
            List<Feedback> allFeedback = adminService.getAllFeedback(null, null);
            assertCondition(!allFeedback.isEmpty(), "Admin feedback list should contain submitted feedback");

            final Long resTicketId = resolvedTicket.getId();
            Optional<Feedback> found = allFeedback.stream()
                    .filter(f -> f.getTicketId().equals(resTicketId))
                    .findFirst();
            assertCondition(found.isPresent(), "Submitted feedback must be in admin list");
            assertCondition(found.get().getTicketNumber() != null, "Joined ticket number must be populated");
            assertCondition(found.get().getStudentName() != null, "Joined student name must be populated");

            System.out.println(" [PASS] Test C: Student Feedback (Resolution Status Check, Rating Bounds, Ownership, Duplicate Guard, Admin List)");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test C failed: " + e.getMessage());
            failed++;
        }

        // Cleanup
        SessionManager.logout();
        try {
            AbandonedConnectionCleanupThread.checkedShutdown();
        } catch (Exception ignored) {}

        System.out.println("====================================================================");
        System.out.println(" Verification Summary: " + passed + " Test Groups Passed, " + failed + " Failed");
        System.out.println("====================================================================");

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
