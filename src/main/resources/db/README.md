# Database Setup Guide: Online Student Helpdesk Ticket System

This guide outlines how to initialize the `helpdesk_db` database on MySQL Server 8.0 using the provided schema script.

---

## 1. Schema Overview

The database uses the **InnoDB** storage engine with `utf8mb4` character set. The tables created are:
1. `users` — Student, Admin, and Support Staff accounts with hashed credentials and roles.
2. `categories` — Ticket classification categories (e.g., Academic, Financial, Technical).
3. `tickets` — Core ticket records referencing students, categories, and staff with priorities and statuses.
4. `ticket_comments` — Threaded commentary on tickets by students and staff.
5. `ticket_history` — Comprehensive audit trail of status changes and administrative notes.
6. `feedback` — Student ratings and comments on resolved/closed tickets (enforces one entry per ticket per student).

*Note: Foreign keys use `ON DELETE RESTRICT` (and `ON DELETE SET NULL` for assigned staff) to prevent accidental cascade deletion of historical records.*

---

## 2. Executing the Script

### Option A: Using MySQL Command-Line Client (Windows PowerShell or Command Prompt)

1. Open PowerShell or Command Prompt.
2. Navigate to the project root directory:
   ```powershell
   cd "c:\Users\Samyak jain\Desktop\OSHDT"
   ```
3. Run the script using the MySQL client (you will be prompted securely for your MySQL password):
   ```powershell
   mysql -u root -p < src/main/resources/db/schema.sql
   ```
   *Alternatively, log into the MySQL shell first and source the file:*
   ```sql
   mysql -u root -p
   -- Once logged in:
   source src/main/resources/db/schema.sql;
   ```

---

### Option B: Using MySQL Workbench

1. Launch **MySQL Workbench** and open your local connection (e.g., `Local instance MySQL80`).
2. Go to **File** -> **Open SQL Script...** (or press `Ctrl + Shift + O`).
3. Select the file:
   `c:\Users\Samyak jain\Desktop\OSHDT\src\main\resources\db\schema.sql`
4. Click the **Execute (Lightning icon)** button (or press `Ctrl + Shift + Enter`) to run the entire script.
5. In the bottom "Action Output" pane, confirm all table creation statements executed with green checkmarks.
6. Refresh the **Schemas** panel on the left to view `helpdesk_db` and its 6 tables.

---

## 3. Verification Queries

After executing the script, run the following queries in MySQL to verify table creation and structure:

### Verify Database Selection & Table Listing
```sql
USE helpdesk_db;

SHOW TABLES;
```

**Expected Output:**
```
+-----------------------+
| Tables_in_helpdesk_db |
+-----------------------+
| categories            |
| feedback              |
| ticket_comments       |
| ticket_history        |
| tickets               |
| users                 |
+-----------------------+
6 rows in set
```

### Verify Table Schema Details
```sql
DESCRIBE users;
DESCRIBE categories;
DESCRIBE tickets;
DESCRIBE ticket_comments;
DESCRIBE ticket_history;
DESCRIBE feedback;
```

### Verify Foreign Key Constraints and Integrity
```sql
SELECT 
    TABLE_NAME, 
    COLUMN_NAME, 
    CONSTRAINT_NAME, 
    REFERENCED_TABLE_NAME, 
    REFERENCED_COLUMN_NAME
FROM 
    INFORMATION_SCHEMA.KEY_COLUMN_USAGE
WHERE 
    TABLE_SCHEMA = 'helpdesk_db' 
    AND REFERENCED_TABLE_NAME IS NOT NULL;
```

---

## 4. Security & Best Practices

- **Never hardcode database passwords** in source code or SQL scripts.
- Keep local connection credentials in a private configuration file excluded from Git (`.gitignore`).
- For production or team environments, grant least-privilege database user permissions rather than using the `root` account directly.
