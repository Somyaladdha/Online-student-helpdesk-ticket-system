# Online Student Helpdesk Ticket System

A production-ready college helpdesk desktop application built with **Java Swing**, **JDBC**, **MySQL 8.0**, and **Apache Maven**, architected according to the **Model-View-Controller (MVC)** design pattern.

---

## Table of Contents
1. [Project Overview & Architecture](#1-project-overview--architecture)
2. [Technology Stack](#2-technology-stack)
3. [Feature Breakdown by Role](#3-feature-breakdown-by-role)
4. [Security Architecture & Controls](#4-security-architecture--controls)
5. [Prerequisites & Windows Setup Guide](#5-prerequisites--windows-setup-guide)
6. [Database Setup & Schema Installation](#6-database-setup--schema-installation)
7. [Secure Administrator Provisioning Procedure](#7-secure-administrator-provisioning-procedure)
8. [Build, Packaging & Execution Commands](#8-build-packaging--execution-commands)
9. [Troubleshooting Guide](#9-troubleshooting-guide)
10. [NSP Demonstration Checklist](#10-nsp-demonstration-checklist)
11. [Role-Based Manual Testing Checklist](#11-role-based-manual-testing-checklist)
12. [Project File Inventory](#12-project-file-inventory)
13. [Known Limitations & Future Enhancements](#13-known-limitations--future-enhancements)

---

## 1. Project Overview & Architecture

The **Online Student Helpdesk Ticket System** provides educational institutions with a secure, centralized portal for students to submit academic, financial, technical, and administrative inquiries. Support staff and administrators can manage, prioritize, assign, audit, and resolve tickets while collecting student satisfaction feedback and compiling executive analytical reports.

### Architectural Pattern: Model-View-Controller (MVC)

The codebase strictly enforces separation of concerns across layered packages:

```
src/main/java/edu/college/helpdesk/
│
├── Main.java                       # Application bootstrap & Look-and-Feel initializer
│
├── model/                          # DOMAIN ENTITIES & DATA TRANSFER OBJECTS
│   ├── User.java                   # User profile entity with Role and status
│   ├── Role.java                   # Role enum (STUDENT, ADMIN, SUPPORT_STAFF)
│   ├── Category.java               # Ticket category entity (Academic, IT, etc.)
│   ├── Ticket.java                 # Ticket entity with timestamps & relational fields
│   ├── Priority.java               # Priority enum (LOW, MEDIUM, HIGH, URGENT)
│   ├── Status.java                 # Status enum (OPEN, IN_PROGRESS, RESOLVED, CLOSED)
│   ├── TicketComment.java          # Threaded comment entity
│   ├── TicketHistory.java          # Audit log entity for status & assignment tracking
│   ├── Feedback.java               # 1-to-5 star student rating and review entity
│   ├── TicketStatistics.java       # Metric counters for dashboards
│   └── ReportData.java             # Comprehensive analytical aggregation model
│
├── dao/                            # DATA ACCESS OBJECTS (JDBC & PreparedStatements)
│   ├── UserDao.java                # User lookups, authentication, and provisioning
│   ├── CategoryDao.java            # Category CRUD, active toggles, FK check
│   ├── TicketDao.java              # Ticket CRUD, multi-criteria filtering, reports
│   ├── TicketCommentDao.java       # Threaded comments insertion & retrieval
│   ├── TicketHistoryDao.java       # Immutable audit trail persistence
│   └── FeedbackDao.java            # Feedback submission & administrative retrieval
│
├── service/                        # BUSINESS LOGIC & DEFENSE-IN-DEPTH SECURITY
│   ├── AuthService.java            # Authentication, registration & BCrypt hashing
│   ├── StudentService.java         # Ticket submission, ownership validation & feedback
│   └── AdminService.java           # Privileged assignment, status matrix & reports
│
├── ui/                             # JAVA SWING PRESENTATION LAYER
│   ├── MainFrame.java              # Landing view / Welcome navigation portal
│   ├── LoginFrame.java             # Role-based authentication & setup banner
│   ├── RegisterFrame.java          # Student registration with validation
│   ├── StudentDashboardFrame.java  # Student home with live metrics & recent tickets
│   ├── CreateTicketFrame.java      # Ticket submission form with auto-numbering
│   ├── MyTicketsFrame.java         # Filtered ticket table with search & pagination
│   ├── TicketDetailsFrame.java     # Conversation thread, audit log & feedback form
│   ├── AdminDashboardFrame.java    # Admin console with global KPI counters
│   ├── AdminTicketsFrame.java      # Global ticket table with multi-parameter filter
│   ├── AdminTicketDetailDialog.java# Admin assignment, status transition & comment dialog
│   ├── ManageCategoriesFrame.java  # Category CRUD & integrity-safe deactivation
│   ├── ManageStaffFrame.java       # Support staff account provisioning & lifecycle
│   ├── AdminFeedbackFrame.java     # Student satisfaction ratings and comments viewer
│   └── AdminReportsFrame.java      # Visual analytics, date filters & CSV export
│
├── util/                           # UTILITIES & SYSTEM INFRASTRUCTURE
│   ├── DatabaseConnection.java     # Connection pooling & JDBC configuration manager
│   ├── SessionManager.java         # Secure in-memory authenticated user session
│   ├── AdminProvisioningUtil.java  # Standalone CLI & GUI Admin setup utility
│   └── CsvExportUtil.java          # RFC 4180 CSV writer & Formula Injection defense
│
└── exception/                      # APPLICATION EXCEPTIONS
    └── DatabaseException.java      # Checked exception wrapper for SQL/data failures
```

---

## 2. Technology Stack

- **User Interface:** Java Swing (Desktop GUI with native Windows Look-and-Feel, responsive layouts, `GridBagLayout`, `BorderLayout`, and custom cell renderers).
- **Runtime Environment:** Java 21 LTS (Oracle JDK 21 / Eclipse Temurin 21).
- **Database Engine:** MySQL Server 8.0 (InnoDB engine, utf8mb4 charset, foreign key constraints with `ON DELETE RESTRICT` / `SET NULL`).
- **Database Connectivity:** JDBC 4.2 via MySQL Connector/J (`com.mysql:mysql-connector-j:8.3.0`).
- **Cryptography & Hashing:** Salted BCrypt (`org.mindrot:jbcrypt:0.4`) with auto-generated 10-round salt.
- **Build & Dependency Management:** Apache Maven 3.8+.
- **Concurrency & Responsiveness:** SwingWorker background worker threads off the Event Dispatch Thread (EDT).

---

## 3. Feature Breakdown by Role

### A. Student Role
- **Self-Registration:** Public registration form restricted strictly to the `STUDENT` role. Enforces valid email formats and minimum 6-character passwords.
- **Secure Authentication:** Email and password login routed automatically to the Student Dashboard.
- **Student Dashboard:** Real-time summary metric cards (Total, Open, In Progress, Resolved, Closed), quick actions, and recent tickets table.
- **Create Support Ticket:** Category dropdown loaded dynamically from active MySQL categories, priority selection (Low, Medium, High, Urgent), form validation (subject ≥ 5 chars, description ≥ 10 chars), and unique ticket number generation (`HD-YYYYMMDD-XXXX`).
- **My Tickets Console:** Dedicated student ticket manager displaying only tickets owned by the authenticated student. Features live search, status filter, category filter, priority filter, pagination (10 per page), and clear/refresh actions.
- **Ticket Details & Discussion:** Detailed ticket overview, threaded conversation area allowing students to post follow-up comments, and audit history.
- **Student Satisfaction Feedback:** Post-resolution feedback form active only when a ticket is `RESOLVED` or `CLOSED`. Provides 1-to-5 star rating and optional comments. Enforces the database unique constraint to prevent duplicate reviews per ticket.

### B. Support Staff Role
- **Account Provisioning:** Accounts are created exclusively by Administrators through the Admin Console. Public self-registration for staff is forbidden.
- **Ticket Assignment:** Eligible for ticket assignment by Administrators. Only active staff accounts are displayed in the assignment selector.
- **Collaboration:** Read student inquiries and post official responses in the ticket discussion thread.

### C. Administrator Role
- **Admin Management Console:** Real-time KPI cards displaying institutional ticket volumes, quick navigation sidebar, and recent tickets feed.
- **All Tickets Management:** Global ticket table displaying student details, category, priority, status, and assigned staff. Multi-parameter search by ticket number, student email, or subject.
- **Ticket Assignment & Workflow Transitions:** Reassign tickets to active support staff and advance ticket statuses through validated state transitions (`OPEN` -> `IN_PROGRESS` -> `RESOLVED` -> `CLOSED` -> `OPEN`). Automatically logs timestamped audit records to `ticket_history`.
- **Category Management:** Create new ticket categories, edit names/descriptions, search, and toggle active status. Foreign key deletion protection prevents deleting categories that have associated tickets.
- **Support Staff Management:** Provision new staff accounts with enterprise password validation, edit staff profiles, toggle active/inactive status, and safeguard against disabling the last admin account.
- **Student Feedback Review:** View institutional ratings and qualitative student feedback, calculate average ratings, and open related ticket details.
- **Reports & Analytics Console:** Interactive reporting dashboard with selectable date presets (`Today`, `Last 7 Days`, `Last 30 Days`, `This Month`, `Custom Range`). Visualizes ticket distributions across categories and priorities, and computes the mathematical average resolution time exclusively for resolved/closed tickets.
- **Secure CSV Export:** One-click export to CSV equipped with spreadsheet formula injection defense and UTF-8 BOM encoding for seamless Microsoft Excel compatibility.

---

## 4. Security Architecture & Controls

### 1. SQL Injection Immunity
- **100% Parameterized Queries:** Every database interaction across `UserDao`, `CategoryDao`, `TicketDao`, `TicketCommentDao`, `TicketHistoryDao`, and `FeedbackDao` utilizes `java.sql.PreparedStatement`.
- User input is never concatenated or interpolated directly into SQL statements.

### 2. Password Security & Cryptography
- Passwords are encrypted using **BCrypt** with unique cryptographic salts (`BCrypt.hashpw(password, BCrypt.gensalt(10))`).
- Plaintext passwords and reversible hashes are never stored in the database or serialized into logs.

### 3. Role Authorization & Defense-in-Depth
- Authorization is validated at both the **UI Presentation Layer** and the **Service/DAO Layer**.
- `AdminService.requireAdmin()` actively queries `SessionManager` on every administrative method call. If an unauthorized student or unauthenticated caller attempts to invoke an admin operation, a `SecurityException` is thrown immediately.
- `TicketDao` enforces ownership checks: `findByIdAndStudentId` and `findFilteredByStudent` mandate that the `student_id` parameter matches `SessionManager.getCurrentUserId()`.

### 4. Spreadsheet Formula Injection Defense (CWE-1236)
- Exporting to CSV presents security risks if untrusted cell content starts with formula triggers.
- `CsvExportUtil.escapeCsvCell()` inspects the first character of every cell. If it starts with `=`, `+`, `-`, `@`, `\t`, or `\r`, a single quote (`'`) is prepended, forcing Excel and Google Sheets to treat the content strictly as text.
- Full RFC 4180 quoting and quote escaping (`replace("\"", "\"\"")`) are applied.
- A UTF-8 Byte Order Mark (`\ufeff`) is written to ensure Microsoft Excel renders accented and international characters cleanly.

### 5. Multi-Threaded Swing Concurrency
- Long-running database operations are executed off the Event Dispatch Thread (EDT) using `javax.swing.SwingWorker`.
- The user interface remains smooth and responsive during query execution, accompanied by visual loading indicators.

---

## 5. Prerequisites & Windows Setup Guide

Before compiling and launching the project on Windows, verify that the following tools are installed:

### 1. Java Development Kit (JDK 21 or later)
- Download and install [Oracle JDK 21](https://www.oracle.com/java/technologies/downloads/) or [Eclipse Temurin 21](https://adoptium.net/).
- Confirm installation in PowerShell:
  ```powershell
  java -version
  javac -version
  ```
- Ensure `JAVA_HOME` is configured in your System Environment Variables (e.g., `C:\Program Files\Java\jdk-21`) and that `%JAVA_HOME%\bin` is in your `PATH`.

### 2. Apache Maven (3.8.0 or later)
- Download [Apache Maven](https://maven.apache.org/download.cgi) and extract to `C:\Program Files\Maven`.
- Add `C:\Program Files\Maven\bin` to your Windows `PATH`.
- Confirm installation in PowerShell:
  ```powershell
  mvn -version
  ```

### 3. MySQL Server 8.0
- Download and install [MySQL Community Server 8.0](https://dev.mysql.com/downloads/mysql/).
- Ensure the MySQL Windows Service is running (`services.msc` -> `MySQL80` -> Running).

---

## 6. Database Setup & Schema Installation

The database schema definition and sample categories are located in:
`src/main/resources/db/schema.sql`

### Step 1: Execute Schema via MySQL Command Line
Open PowerShell and navigate to the project directory:
```powershell
cd "c:\Users\Samyak jain\Desktop\OSHDT"
mysql -u root -p < src/main/resources/db/schema.sql
```
*(Enter your MySQL root password when prompted).*

*Alternatively, execute via MySQL Workbench:*
1. Open MySQL Workbench and connect to your local MySQL instance.
2. Go to **File** -> **Open SQL Script...** and select `src/main/resources/db/schema.sql`.
3. Click the **Execute (Lightning)** icon (`Ctrl+Shift+Enter`) to create `helpdesk_db` and its 6 relational tables (`users`, `categories`, `tickets`, `ticket_comments`, `ticket_history`, `feedback`).

### Step 2: Configure Database Credentials
Create or edit `src/main/resources/db.properties` (or `db.properties` in the project root):
```properties
db.url=jdbc:mysql://localhost:3306/helpdesk_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
db.user=root
db.password=YOUR_MYSQL_PASSWORD
db.pool.maxTotal=10
db.pool.maxIdle=5
db.pool.minIdle=1
db.loginTimeoutSeconds=5
```

---

## 7. Secure Administrator Provisioning Procedure

To prevent unauthorized access, **there are no default passwords or backdoor admin accounts**. Public user registration creates `STUDENT` accounts only.

An administrator account must be provisioned using one of the two authorized procedures below:

### Procedure A: Provisioning via GUI Setup Dialog (Recommended)
1. Launch the application:
   ```powershell
   mvn exec:java
   ```
2. On the Welcome Screen (`MainFrame`), click the **Admin Setup Utility** button.
   *(Or if you open the Login screen and no admin exists, click the amber "Setup Administrator" banner).*
3. Enter the Administrator's Full Name, Institutional Email, and Master Password.
4. The system validates password complexity:
   - Minimum 8 characters.
   - At least one uppercase letter (`A-Z`).
   - At least one lowercase letter (`a-z`).
   - At least one digit (`0-9`).
   - At least one special symbol (`!@#$%^&*()_+-=[]{}|;:,.<>?`).
5. Upon confirmation, the utility hashes the password with BCrypt and inserts the account with `role = 'ADMIN'`.

### Procedure B: Provisioning via CLI Console Utility
Run the standalone provisioning utility directly from PowerShell:
```powershell
mvn exec:java -Dexec.mainClass="edu.college.helpdesk.util.AdminProvisioningUtil"
```
Follow the interactive prompts to provision the master administrator.

---

## 8. Build, Packaging & Execution Commands

### 1. Compile the Project
```powershell
mvn clean compile
```

### 2. Execute Automated Test Suites
Run the comprehensive test suites against the database:
```powershell
# Reports, Analytics & CSV Export Test (5 Passed)
mvn exec:java -Dexec.mainClass="edu.college.helpdesk.ui.ReportsAndCsvExportTest"

# Category, Staff Provisioning & Student Feedback Test (3 Test Groups Passed)
mvn exec:java -Dexec.mainClass="edu.college.helpdesk.ui.AdminModulesAndFeedbackTest"

# Admin Ticket Assignment, Workflow & Audit Trail Test (7 Passed)
mvn exec:java -Dexec.mainClass="edu.college.helpdesk.ui.AdminTicketManagementTest"

# Live Database End-to-End Workflow Test (9 Passed)
mvn exec:java -Dexec.mainClass="edu.college.helpdesk.ui.LiveDatabaseE2ETest"

# My Tickets Ownership & Security Logic Test (6 Passed)
mvn exec:java -Dexec.mainClass="edu.college.helpdesk.ui.MyTicketsModuleTest"
```

### 3. Launch the Application via Maven
```powershell
mvn exec:java
```

### 4. Package Standalone Executable JAR
```powershell
mvn clean package -DskipTests
```
This builds the application archive and copies all runtime dependencies (`mysql-connector-j`, `jbcrypt`, etc.) into `target/lib/`.

### 5. Run Standalone JAR via Java
```powershell
java -jar target/online-student-helpdesk-1.0-SNAPSHOT.jar
```
*Or using the explicit classpath:*
```powershell
java -cp "target/online-student-helpdesk-1.0-SNAPSHOT.jar;target/lib/*" edu.college.helpdesk.Main
```

---

## 9. Troubleshooting Guide

| Problem / Error | Root Cause | Solution |
| :--- | :--- | :--- |
| **`Communications link failure: Connection refused`** | MySQL Service is stopped or running on a non-default port. | Open Windows `services.msc`, locate `MySQL80`, and click **Start**. Verify port 3306 with `netstat -ano \| findstr 3306`. |
| **`Access denied for user 'root'@'localhost'`** | Incorrect password in `db.properties`. | Verify your MySQL password. Update `db.password` in `src/main/resources/db.properties`. |
| **`Public Key Retrieval is not allowed`** | MySQL 8.0 `caching_sha2_password` security requirement. | Ensure `allowPublicKeyRetrieval=true` and `useSSL=false` are present in `db.url` in `db.properties`. |
| **`Table 'helpdesk_db.users' doesn't exist`** | Schema has not been imported into MySQL. | Run `mysql -u root -p < src/main/resources/db/schema.sql` to initialize all 6 tables. |
| **No Admin Account Warning on Login** | No user with role `ADMIN` exists in the database. | Click **Setup Administrator** on the login banner or run `AdminProvisioningUtil` to provision an admin. |
| **`java.awt.HeadlessException` during CLI test** | Running Swing frames in an environment without a desktop display. | The system logic tests (`MyTicketsModuleTest`, `ReportsAndCsvExportTest`) run headless. Ensure display is active for GUI views. |

---

## 10. NSP Demonstration Checklist

Follow this structured demonstration script when presenting the system to evaluators, professors, or stakeholders:

```
[ ] STEP 1: INITIAL SYSTEM LAUNCH
    1. Run: mvn exec:java
    2. Point out the native look-and-feel, clean typography, and portal navigation.
    3. Note the dual access paths: "Sign In / Login", "Register Student", and "Admin Setup Utility".

[ ] STEP 2: STUDENT REGISTRATION & AUTHENTICATION
    1. Click "Register Student".
    2. Register a new student (e.g., student@college.edu, password: Password123!).
    3. Demonstrate validation: invalid email format or short password is rejected.
    4. Sign in with the registered student credentials.
    5. Show routing to StudentDashboardFrame with personalized greeting and zero-state counters.

[ ] STEP 3: TICKET CREATION & AUTO-NUMBERING
    1. From Student Dashboard, click "Create New Ticket".
    2. Select Category (e.g., "Financial / Scholarship"), Priority "High".
    3. Enter Subject: "Scholarship Disbursement Inquiry".
    4. Enter Description: "My scholarship payment for the fall term has not been credited yet."
    5. Submit ticket. Show generated Ticket Number: HD-YYYYMMDD-XXXX.

[ ] STEP 4: MY TICKETS CONSOLE & FILTERING
    1. Navigate to "My Tickets".
    2. Demonstrate live filtering by Status ("OPEN"), Priority ("HIGH"), and Category.
    3. Type search keyword in search bar and click Search.
    4. Click "Clear Filters" to restore complete ticket list.

[ ] STEP 5: TICKET DETAILS & DISCUSSION THREAD
    1. Double-click or select ticket and click "View Details".
    2. Show ticket metadata, status badge, and discussion timeline.
    3. Add a student comment: "Attaching bank confirmation number for reference."
    4. Verify the comment appears immediately with timestamp and author name.
    5. Click "Log Out" to return to the login screen.

[ ] STEP 6: ADMIN AUTHENTICATION & DASHBOARD
    1. Sign in with Admin credentials.
    2. Show automatic routing to AdminDashboardFrame.
    3. Point out live KPI metric cards (Total, Open, In Progress, Resolved, Closed) matching real database counts.

[ ] STEP 7: ADMIN TICKET MANAGEMENT & STAFF ASSIGNMENT
    1. Click "All Tickets" in the sidebar navigation.
    2. Filter by status "OPEN" to locate the newly created ticket.
    3. Click "Manage Ticket".
    4. Assign ticket to an active Support Staff member from the database dropdown.
    5. Change status from "OPEN" to "IN_PROGRESS".
    6. Enter administrative note: "Assigned to accounts team for payment verification."
    7. Save changes. Show that the status, assignment, and ticket_history audit log update atomically.

[ ] STEP 8: RESOLUTION & STUDENT FEEDBACK WORKFLOW
    1. Open ticket again as Admin and advance status to "RESOLVED".
    2. Log out and sign back in as the Student.
    3. Open the resolved ticket in TicketDetailsFrame.
    4. Point out that the Student Feedback Card is now unlocked.
    5. Select 5 Stars rating, type: "Excellent turnaround time and helpful response!"
    6. Click "Submit Feedback". Confirm successful submission.
    7. Attempt to submit feedback again: demonstrate the duplicate protection error dialog.

[ ] STEP 9: CATEGORY & STAFF MANAGEMENT CONSOLES
    1. Log in again as Admin.
    2. Click "Manage Categories": demonstrate adding a new category and toggling active status.
    3. Click "Manage Staff": demonstrate provisioning a support staff account with password complexity validation.
    4. Click "Student Feedback": show the 5-star rating and comment submitted in Step 8.

[ ] STEP 10: REPORTS, ANALYTICS & SECURE CSV EXPORT
    1. Click "Reports" in the Admin sidebar.
    2. Show real-time KPI metrics, Category Distribution table, and Priority Distribution table.
    3. Point out the Mathematical Average Resolution Time (e.g., "12m 45s") calculated only on resolved tickets.
    4. Select date range presets ("Last 7 Days", "This Month") and custom date picker.
    5. Switch to the "Detailed Ticket Log" tab.
    6. Click "Export to CSV": select file location and save.
    7. Open the exported CSV file in Microsoft Excel or Notepad:
       - Verify UTF-8 BOM encoding.
       - Demonstrate formula injection defense: values starting with =, +, -, @ are safely prepended with a single quote.
```

---

## 11. Role-Based Manual Testing Checklist

### Test Matrix: Student Role
- [x] **ST-01:** Registration fails when full name is empty, email is malformed, or password < 6 characters.
- [x] **ST-02:** Registration succeeds for valid inputs and stores salted BCrypt hash.
- [x] **ST-03:** Student login succeeds with correct credentials and routes to `StudentDashboardFrame`.
- [x] **ST-04:** Student login fails with incorrect password or unregistered email with safe error message.
- [x] **ST-05:** Student Dashboard displays actual ticket counts for current student only.
- [x] **ST-06:** Ticket creation validates subject (≥ 5 chars) and description (≥ 10 chars).
- [x] **ST-07:** Ticket creation generates unique `HD-YYYYMMDD-XXXX` ticket number and inserts into MySQL.
- [x] **ST-08:** `MyTicketsFrame` displays only tickets belonging to authenticated student.
- [x] **ST-09:** Multi-criteria filters (Search, Status, Category, Priority) work simultaneously.
- [x] **ST-10:** Pagination controls navigate correctly across ticket result pages.
- [x] **ST-11:** `TicketDetailsFrame` shows complete ticket metadata and comments thread.
- [x] **ST-12:** Student can post new comments to the conversation thread.
- [x] **ST-13:** Feedback form remains hidden/disabled for `OPEN` and `IN_PROGRESS` tickets.
- [x] **ST-14:** Feedback form activates for `RESOLVED` and `CLOSED` tickets.
- [x] **ST-15:** Duplicate feedback submission is blocked gracefully by unique constraint handler.
- [x] **ST-16:** Student logout clears in-memory session and redirects to `LoginFrame`.

### Test Matrix: Administrator Role
- [x] **AD-01:** Admin login routes directly to `AdminDashboardFrame`.
- [x] **AD-02:** Unauthenticated or Student access to `AdminDashboardFrame` triggers access denied dialog.
- [x] **AD-03:** Global dashboard counters reflect total, open, in-progress, resolved, and closed counts.
- [x] **AD-04:** `AdminTicketsFrame` displays all tickets across all students in the institution.
- [x] **AD-05:** Staff assignment dropdown populates with active `SUPPORT_STAFF` accounts only.
- [x] **AD-06:** Ticket status transition validates legal state progression and updates database atomically.
- [x] **AD-07:** Status changes and staff assignments create immutable entries in `ticket_history`.
- [x] **AD-08:** `ManageCategoriesFrame` allows adding, editing, and toggling active status of categories.
- [x] **AD-09:** Category deletion is blocked if tickets reference the category (`ON DELETE RESTRICT`).
- [x] **AD-10:** `ManageStaffFrame` provisions support staff with strict password complexity checks.
- [x] **AD-11:** Admin account deactivation safeguard prevents disabling the last remaining admin.
- [x] **AD-12:** `AdminFeedbackFrame` displays student ratings, comments, and average institutional score.
- [x] **AD-13:** `AdminReportsFrame` loads volume metrics, category breakdown, and priority breakdown.
- [x] **AD-14:** Average resolution time calculation excludes unresolved tickets (`resolved_at IS NULL`).
- [x] **AD-15:** Date filtering validates date formats and enforces `startDate <= endDate`.
- [x] **AD-16:** CSV export writes UTF-8 BOM and sanitizes formula injection characters (`=`, `+`, `-`, `@`).

---

## 12. Project File Inventory

### Core Entry & Models (`edu.college.helpdesk.model`)
- [`Main.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/Main.java): Application bootstrap class initializing Look-and-Feel on the Swing EDT.
- [`User.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/User.java): Model representing users with ID, full name, email, role, and active status.
- [`Role.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/Role.java): Enumeration for `STUDENT`, `ADMIN`, and `SUPPORT_STAFF`.
- [`Category.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/Category.java): Model representing ticket categories.
- [`Ticket.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/Ticket.java): Ticket model containing ticket numbers, foreign keys, timestamps, and relations.
- [`Priority.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/Priority.java): Enumeration for `LOW`, `MEDIUM`, `HIGH`, `URGENT`.
- [`Status.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/Status.java): Enumeration for `OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`.
- [`TicketComment.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/TicketComment.java): Model for threaded discussion comments.
- [`TicketHistory.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/TicketHistory.java): Model for audit trail entries.
- [`Feedback.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/Feedback.java): Model for 1-5 star ratings and comments.
- [`TicketStatistics.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/TicketStatistics.java): Container for dashboard volume metrics.
- [`ReportData.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/model/ReportData.java): Aggregation model for analytical metrics and distributions.

### Data Access Layer (`edu.college.helpdesk.dao`)
- [`UserDao.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/dao/UserDao.java): PreparedStatement queries for user lookup, creation, and staff listing.
- [`CategoryDao.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/dao/CategoryDao.java): CRUD operations and active status queries for categories.
- [`TicketDao.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/dao/TicketDao.java): Comprehensive ticket persistence, filtering, reporting, and statistics.
- [`TicketCommentDao.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/dao/TicketCommentDao.java): Discussion comments insertion and retrieval.
- [`TicketHistoryDao.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/dao/TicketHistoryDao.java): Audit log insertion and retrieval.
- [`FeedbackDao.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/dao/FeedbackDao.java): Feedback submission, duplicate checking, and admin retrieval.

### Service Layer (`edu.college.helpdesk.service`)
- [`AuthService.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/service/AuthService.java): Authenticates credentials, registers students, checks for admin existence.
- [`StudentService.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/service/StudentService.java): Validates ticket submissions, enforces student ownership, and handles feedback.
- [`AdminService.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/service/AdminService.java): Enforces `requireAdmin()`, manages ticket workflow, staff, categories, and reports.

### User Interface Layer (`edu.college.helpdesk.ui`)
- [`MainFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/MainFrame.java): Welcome portal with login, registration, and admin setup entry points.
- [`LoginFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/LoginFrame.java): Secure sign-in dialog with dynamic role routing and setup banner.
- [`RegisterFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/RegisterFrame.java): Student registration view.
- [`StudentDashboardFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/StudentDashboardFrame.java): Student homepage with live metrics and navigation.
- [`CreateTicketFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/CreateTicketFrame.java): Ticket creation form.
- [`MyTicketsFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/MyTicketsFrame.java): Student ticket table with filters and pagination.
- [`TicketDetailsFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/TicketDetailsFrame.java): Conversation thread, audit timeline, and feedback form.
- [`AdminDashboardFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/AdminDashboardFrame.java): Admin management console with system-wide counters.
- [`AdminTicketsFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/AdminTicketsFrame.java): Global ticket table with search and filters.
- [`AdminTicketDetailDialog.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/AdminTicketDetailDialog.java): Admin workflow dialog for staff assignment and status updates.
- [`ManageCategoriesFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/ManageCategoriesFrame.java): Category management view.
- [`ManageStaffFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/ManageStaffFrame.java): Support staff provisioning and lifecycle view.
- [`AdminFeedbackFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/AdminFeedbackFrame.java): Student feedback inspection console.
- [`AdminReportsFrame.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/ui/AdminReportsFrame.java): Interactive analytics, date presets, and CSV export.

### Utility & Infrastructure (`edu.college.helpdesk.util`)
- [`DatabaseConnection.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/util/DatabaseConnection.java): Centralized connection pooling and credentials loader.
- [`SessionManager.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/util/SessionManager.java): Authenticated session state store.
- [`AdminProvisioningUtil.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/util/AdminProvisioningUtil.java): CLI and GUI Admin account provisioning utility.
- [`CsvExportUtil.java`](file:///c:/Users/Samyak%20jain/Desktop/OSHDT/src/main/java/edu/college/helpdesk/util/CsvExportUtil.java): RFC 4180 CSV builder with formula injection defense and UTF-8 BOM.

---

## 13. Known Limitations & Future Enhancements

1. **Attachment Uploads:**
   - *Current State:* Tickets and comments support rich text descriptions.
   - *Future Enhancement:* Add file upload capabilities (PDF, PNG, JPG) using an external storage bucket or local directory with hash-based file naming and MIME-type validation.
2. **Real-Time Push Notifications:**
   - *Current State:* The desktop application uses asynchronous polling and explicit "Refresh" buttons to update table states.
   - *Future Enhancement:* Integrate WebSocket or MySQL trigger-based Pub/Sub notifications for instant desktop toast notifications when tickets are updated or assigned.
3. **Automated Email & SMS Alerts:**
   - *Current State:* Workflow transitions are logged to `ticket_history` in MySQL.
   - *Future Enhancement:* Integrate an SMTP/JavaMail service or SMS gateway to automatically notify students when their ticket status changes to `RESOLVED`.
4. **Cross-Platform Mobile Client:**
   - *Current State:* Native desktop Java Swing application.
   - *Future Enhancement:* Expose RESTful endpoints using a lightweight Spring Boot or Micronaut backend to allow companion Flutter or React Native mobile apps.
