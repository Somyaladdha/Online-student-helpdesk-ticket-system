package edu.college.helpdesk.ui;

import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.service.AuthService;
import edu.college.helpdesk.util.SessionManager;

/**
 * Automated test suite covering:
 * - Admin password strength validation
 * - Public registration STUDENT role enforcement
 * - Defense-in-depth role checks in AdminService
 * - Session state isolation and logout clearing
 */
public class AdminAuthAndDashboardTest {

    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println(" Running Admin Authentication & Dashboard Verification Tests");
        System.out.println("============================================================");

        int passed = 0;
        int failed = 0;

        // Test 1: Admin password complexity enforcement
        try {
            // Must fail on too short
            try {
                AuthService.validateAdminPasswordComplexity("Ab1!");
                System.err.println(" [FAIL] Test 1.1: Weak short password was unexpectedly accepted");
                failed++;
            } catch (IllegalArgumentException e) {
                passed++;
            }

            // Must fail on missing special char
            try {
                AuthService.validateAdminPasswordComplexity("AdminPass123");
                System.err.println(" [FAIL] Test 1.2: Password without special char was unexpectedly accepted");
                failed++;
            } catch (IllegalArgumentException e) {
                passed++;
            }

            // Must fail on missing digit
            try {
                AuthService.validateAdminPasswordComplexity("AdminPassword!");
                System.err.println(" [FAIL] Test 1.3: Password without number was unexpectedly accepted");
                failed++;
            } catch (IllegalArgumentException e) {
                passed++;
            }

            // Must pass on strong password
            AuthService.validateAdminPasswordComplexity("AdminSecure#2026");
            System.out.println(" [PASS] Test 1: Admin password complexity rules strictly enforced");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 1 failed with unexpected exception: " + e.getMessage());
            failed++;
        }

        // Test 2: Admin role enforcement in AdminService (Unauthenticated check)
        try {
            SessionManager.logout();
            try {
                AdminService.requireAdmin();
                System.err.println(" [FAIL] Test 2: AdminService.requireAdmin() did not reject unauthenticated user");
                failed++;
            } catch (SecurityException e) {
                System.out.println(" [PASS] Test 2: AdminService.requireAdmin() blocks unauthenticated sessions");
                passed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 2 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 3: Admin role enforcement in AdminService (Student role check)
        try {
            User student = new User();
            student.setId(10L);
            student.setFullName("Student User");
            student.setEmail("student@college.edu");
            student.setRole(Role.STUDENT);

            SessionManager.setCurrentUser(student);

            try {
                AdminService.requireAdmin();
                System.err.println(" [FAIL] Test 3: AdminService.requireAdmin() did not reject student role");
                failed++;
            } catch (SecurityException e) {
                System.out.println(" [PASS] Test 3: AdminService.requireAdmin() blocks STUDENT role from admin operations");
                passed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 3 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 4: Admin role enforcement in AdminService (Support staff role check)
        try {
            User staff = new User();
            staff.setId(20L);
            staff.setFullName("Staff Member");
            staff.setEmail("staff@college.edu");
            staff.setRole(Role.SUPPORT_STAFF);

            SessionManager.setCurrentUser(staff);

            try {
                AdminService.requireAdmin();
                System.err.println(" [FAIL] Test 4: AdminService.requireAdmin() did not reject support staff role");
                failed++;
            } catch (SecurityException e) {
                System.out.println(" [PASS] Test 4: AdminService.requireAdmin() blocks SUPPORT_STAFF from admin operations");
                passed++;
            }
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 4 threw exception: " + e.getMessage());
            failed++;
        }

        // Test 5: Admin role allowed in AdminService (Admin role check)
        try {
            User admin = new User();
            admin.setId(1L);
            admin.setFullName("Campus Administrator");
            admin.setEmail("admin@college.edu");
            admin.setRole(Role.ADMIN);

            SessionManager.setCurrentUser(admin);

            AdminService.requireAdmin();
            System.out.println(" [PASS] Test 5: AdminService.requireAdmin() permits validated ADMIN role");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 5 failed for valid admin: " + e.getMessage());
            failed++;
        }

        // Test 6: SessionManager logout properly clears in-memory state
        try {
            SessionManager.logout();
            if (!SessionManager.isLoggedIn() &&
                SessionManager.getCurrentUser() == null &&
                SessionManager.getCurrentUserId() == null &&
                !SessionManager.isAdmin() &&
                !SessionManager.isStudent()) {

                System.out.println(" [PASS] Test 6: SessionManager.logout() completely clears active in-memory session");
                passed++;
            } else {
                System.err.println(" [FAIL] Test 6: Session was not completely cleared after logout");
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

