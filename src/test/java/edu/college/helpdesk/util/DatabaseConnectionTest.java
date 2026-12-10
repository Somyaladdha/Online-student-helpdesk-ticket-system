package edu.college.helpdesk.util;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

/**
 * Diagnostic test utility to verify JDBC connectivity to MySQL helpdesk_db.
 * Credentials and secrets are never exposed in log outputs.
 */
public class DatabaseConnectionTest {

    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println(" Online Student Helpdesk: Database Connection Test");
        System.out.println("============================================================");
        System.out.println(" Target JDBC URL: " + DatabaseConnection.getResolvedUrl());
        System.out.println(" Database User  : " + DatabaseConnection.getResolvedUser());
        System.out.println(" Password Status: [PROTECTED - Not displayed]");
        System.out.println("------------------------------------------------------------");
        System.out.println(" Attempting connection...");

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn != null && !conn.isClosed()) {
                DatabaseMetaData metaData = conn.getMetaData();

                System.out.println(" [SUCCESS] Connection successfully established!");
                System.out.println(" Database Product : " + metaData.getDatabaseProductName() + " " + metaData.getDatabaseProductVersion());
                System.out.println(" Driver Name      : " + metaData.getDriverName());
                System.out.println(" Driver Version   : " + metaData.getDriverVersion());
                System.out.println(" Catalog / DB     : " + conn.getCatalog());
                System.out.println(" Connection Valid : " + conn.isValid(5));
                System.out.println("============================================================");
            }
        } catch (SQLException ex) {
            System.err.println(" [FAILURE] Unable to connect to MySQL database.");
            System.err.println(" Error Message : " + ex.getMessage());
            System.err.println(" SQL State     : " + ex.getSQLState());
            System.err.println(" Vendor Code   : " + ex.getErrorCode());
            System.err.println("------------------------------------------------------------");
            System.err.println(" Windows Troubleshooting Guide:");
            System.err.println(" 1. Check if MySQL service is running in PowerShell:");
            System.err.println("      Get-Service -Name MySQL80");
            System.err.println(" 2. If stopped, start the service as Administrator:");
            System.err.println("      Start-Service -Name MySQL80");
            System.err.println(" 3. Set your database credentials using either:");
            System.err.println("      Option A (Properties File): Create 'db.properties' in project root");
            System.err.println("                                  with db.user=root and db.password=<your_password>");
            System.err.println("      Option B (PowerShell Env) : $env:DB_PASSWORD=\"<your_password>\"");
            System.err.println(" 4. Verify helpdesk_db database and tables exist:");
            System.err.println("      mysql -u root -p < src/main/resources/db/schema.sql");
            System.err.println("============================================================");
        } finally {
            // Gracefully stop MySQL Connector/J cleanup thread to allow immediate exit
            try {
                com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
            } catch (Exception ignored) {
                // Ignore cleanup issues
            }
        }
    }
}
