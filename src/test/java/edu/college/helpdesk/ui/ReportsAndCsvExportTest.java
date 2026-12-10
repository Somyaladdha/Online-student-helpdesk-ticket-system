package edu.college.helpdesk.ui;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import edu.college.helpdesk.dao.UserDao;
import edu.college.helpdesk.model.Priority;
import edu.college.helpdesk.model.ReportData;
import edu.college.helpdesk.model.Role;
import edu.college.helpdesk.model.User;
import edu.college.helpdesk.service.AdminService;
import edu.college.helpdesk.util.CsvExportUtil;
import edu.college.helpdesk.util.SessionManager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

/**
 * Focused Unit and Integration Tests for:
 * 1. CSV Formula Injection defense (CWE-1236) and RFC 4180 escaping.
 * 2. Report date range validation logic.
 * 3. Average resolution time duration formatting.
 * 4. Service-layer ADMIN authorization protection for reports.
 * 5. Real database report metric aggregation.
 */
public class ReportsAndCsvExportTest {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println(" Running Reports, Analytics & CSV Export Verification Tests");
        System.out.println("====================================================================");

        int passed = 0;
        int failed = 0;

        AdminService adminService = new AdminService();
        UserDao userDao = new UserDao();

        // -------------------------------------------------------------
        // Test 1: CSV Formula Injection Prevention
        // -------------------------------------------------------------
        try {
            // Dangerous prefixes that could trigger execution in Excel
            String formulaEq = "=SUM(A1:A10)";
            String formulaPlus = "+cmd|' /C calc'!A0";
            String formulaMinus = "-2+3*cmd|' /C calc'!A0";
            String formulaAt = "@SUM(1+1)";
            String formulaTab = "\t=cmd|' /C calc'!A0";
            String formulaCr = "\r=1+1";

            assertCondition(CsvExportUtil.escapeCsvCell(formulaEq).startsWith("'="), "Formula starting with '=' must be prefixed with single quote");
            assertCondition(CsvExportUtil.escapeCsvCell(formulaPlus).startsWith("'+"), "Formula starting with '+' must be prefixed with single quote");
            assertCondition(CsvExportUtil.escapeCsvCell(formulaMinus).startsWith("'-"), "Formula starting with '-' must be prefixed with single quote");
            assertCondition(CsvExportUtil.escapeCsvCell(formulaAt).startsWith("'@"), "Formula starting with '@' must be prefixed with single quote");
            assertCondition(CsvExportUtil.escapeCsvCell(formulaTab).contains("'\t"), "Formula starting with '\\t' must be prefixed with single quote");
            assertCondition(CsvExportUtil.escapeCsvCell(formulaCr).contains("'\r"), "Formula starting with '\\r' must be prefixed with single quote");

            // Safe values must not be mangled
            assertCondition(CsvExportUtil.escapeCsvCell("TCK-20261029-0001").equals("TCK-20261029-0001"), "Standard ticket number must remain clean");
            assertCondition(CsvExportUtil.escapeCsvCell("Standard issue text").equals("Standard issue text"), "Standard text must remain clean");

            // Fields with commas or quotes
            String textWithComma = "Academic Inquiries, Registration";
            assertCondition(CsvExportUtil.escapeCsvCell(textWithComma).equals("\"Academic Inquiries, Registration\""), "Comma must cause quotes");

            String textWithQuote = "Computer \"B-12\" Broken";
            assertCondition(CsvExportUtil.escapeCsvCell(textWithQuote).equals("\"Computer \"\"B-12\"\" Broken\""), "Internal quotes must be doubled");

            System.out.println(" [PASS] Test 1: CSV Formula Injection prevention and RFC 4180 escaping verified");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 1 failed: " + e.getMessage());
            failed++;
        }

        // -------------------------------------------------------------
        // Test 2: CSV File Writing with UTF-8 BOM
        // -------------------------------------------------------------
        try {
            File tempFile = File.createTempFile("helpdesk-test-export-", ".csv");
            tempFile.deleteOnExit();

            List<String[]> rows = List.of(
                    new String[]{"Ticket #", "Subject", "Formula Test"},
                    new String[]{"TCK-001", "Lab Issue", "=1+1"},
                    new String[]{"TCK-002", "Special Characters: ä, ö, ü, ₹", "@SAFE"}
            );

            CsvExportUtil.writeCsv(tempFile, rows);
            assertCondition(tempFile.exists() && tempFile.length() > 0, "CSV file must be created on disk");

            byte[] bytes = Files.readAllBytes(tempFile.toPath());
            assertCondition(bytes.length >= 3 && bytes[0] == (byte) 0xEF && bytes[1] == (byte) 0xBB && bytes[2] == (byte) 0xBF,
                    "CSV must begin with UTF-8 BOM (0xEF, 0xBB, 0xBF) for Excel Unicode compatibility");

            String content = Files.readString(tempFile.toPath());
            assertCondition(content.contains("TCK-001"), "File content must contain ticket number");
            assertCondition(content.contains("'=1+1"), "File content must contain sanitized formula");

            System.out.println(" [PASS] Test 2: Secure CSV file writing with UTF-8 BOM verified");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 2 failed: " + e.getMessage());
            failed++;
        }

        // -------------------------------------------------------------
        // Test 3: Average Resolution Time Duration Formatting
        // -------------------------------------------------------------
        try {
            ReportData data = new ReportData();

            // Null seconds
            data.setAvgResolutionSeconds(null);
            assertCondition(data.getFormattedAvgResolutionTime().equals("N/A (No resolved tickets)"), "Null seconds must format as N/A");

            // Zero seconds
            data.setAvgResolutionSeconds(0.0);
            assertCondition(data.getFormattedAvgResolutionTime().equals("N/A (No resolved tickets)"), "Zero seconds must format as N/A");

            // 45 seconds
            data.setAvgResolutionSeconds(45.0);
            assertCondition(data.getFormattedAvgResolutionTime().equals("45s"), "45 seconds must format as 45s");

            // 20 minutes (1200 seconds)
            data.setAvgResolutionSeconds(1200.0);
            assertCondition(data.getFormattedAvgResolutionTime().equals("20m"), "1200 seconds must format as 20m");

            // 2 hours, 15 minutes (8100 seconds)
            data.setAvgResolutionSeconds(8100.0);
            assertCondition(data.getFormattedAvgResolutionTime().equals("2h 15m"), "8100 seconds must format as 2h 15m");

            // 1 day, 4 hours, 30 minutes (102600 seconds)
            data.setAvgResolutionSeconds(102600.0);
            assertCondition(data.getFormattedAvgResolutionTime().equals("1d 4h 30m"), "102600 seconds must format as 1d 4h 30m");

            System.out.println(" [PASS] Test 3: Statistical average resolution time formatting verified");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 3 failed: " + e.getMessage());
            failed++;
        }

        // -------------------------------------------------------------
        // Test 4: Report Date Range Validation
        // -------------------------------------------------------------
        try {
            SessionManager.logout();

            // Unauthenticated check
            boolean unauthBlocked = false;
            try {
                adminService.getReportData(LocalDate.now(), LocalDate.now());
            } catch (SecurityException e) {
                unauthBlocked = true;
            }
            assertCondition(unauthBlocked, "Unauthenticated user must be blocked from report service");

            // Student check
            User student = new User();
            student.setId(500L);
            student.setFullName("Student User");
            student.setRole(Role.STUDENT);
            SessionManager.setCurrentUser(student);

            boolean studentBlocked = false;
            try {
                adminService.getReportData(LocalDate.now(), LocalDate.now());
            } catch (SecurityException e) {
                studentBlocked = true;
            }
            assertCondition(studentBlocked, "Student must be blocked from report service");

            // Admin session
            User admin = userDao.findByEmail("admin@college.edu").orElse(null);
            assertCondition(admin != null, "Admin account must exist");
            SessionManager.setCurrentUser(admin);

            // Invalid date range: start after end
            boolean invalidRangeBlocked = false;
            try {
                adminService.getReportData(LocalDate.now().plusDays(5), LocalDate.now());
            } catch (IllegalArgumentException e) {
                invalidRangeBlocked = true;
            }
            assertCondition(invalidRangeBlocked, "Start date after end date must throw IllegalArgumentException");

            System.out.println(" [PASS] Test 4: Report date validation and service-layer role authorization verified");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 4 failed: " + e.getMessage());
            failed++;
        }

        // -------------------------------------------------------------
        // Test 5: Live Database Report Generation
        // -------------------------------------------------------------
        try {
            User admin = userDao.findByEmail("admin@college.edu").orElseThrow();
            SessionManager.setCurrentUser(admin);

            // All-time report
            ReportData allTimeData = adminService.getReportData(null, null);
            assertCondition(allTimeData != null, "Report data must not be null");
            assertCondition(allTimeData.getTotalCount() >= 0, "Total count must be non-negative");
            assertCondition(allTimeData.getTotalCount() == (allTimeData.getOpenCount() + allTimeData.getInProgressCount() +
                    allTimeData.getResolvedCount() + allTimeData.getClosedCount()),
                    "Sum of status counts must equal total count");

            // Category distribution check
            assertCondition(!allTimeData.getCategoryDistribution().isEmpty(), "Category distribution should contain categories");

            // Priority distribution check
            assertCondition(allTimeData.getPriorityDistribution().containsKey(Priority.LOW), "Must contain LOW priority");
            assertCondition(allTimeData.getPriorityDistribution().containsKey(Priority.MEDIUM), "Must contain MEDIUM priority");
            assertCondition(allTimeData.getPriorityDistribution().containsKey(Priority.HIGH), "Must contain HIGH priority");
            assertCondition(allTimeData.getPriorityDistribution().containsKey(Priority.URGENT), "Must contain URGENT priority");

            // Detailed tickets list check
            assertCondition(allTimeData.getDetailedTickets().size() == allTimeData.getTotalCount(),
                    "Detailed tickets list size must match total count");

            // Preset date window check (e.g. today)
            ReportData todayData = adminService.getReportData(LocalDate.now(), LocalDate.now());
            assertCondition(todayData != null, "Today's report data must not be null");
            assertCondition(todayData.getTotalCount() <= allTimeData.getTotalCount(), "Today's count must be <= all-time count");

            System.out.println(" [PASS] Test 5: Live MySQL database report aggregation and calculations verified");
            passed++;
        } catch (Exception e) {
            System.err.println(" [FAIL] Test 5 failed: " + e.getMessage());
            failed++;
        }

        // Cleanup
        SessionManager.logout();
        try {
            AbandonedConnectionCleanupThread.checkedShutdown();
        } catch (Exception ignored) {}

        System.out.println("====================================================================");
        System.out.println(" Summary: " + passed + " Passed, " + failed + " Failed");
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
