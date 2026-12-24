# Requirements Specification

**Module:** ICT 431-2 – Object-Oriented Design Patterns and Principles  
**Project:** SOLID Principles Library Management System  
**Document Phase:** Initial Implementation & Design Preparation

---

## 1. Specification Availability Notice

No external university assignment specification document (PDF/DOCX) was present in the project workspace or parent directory at the time of initial design. Consequently, this document explicitly separates **Confirmed Baseline Requirements** (established from the prompt and project setup) from **Proposed Functional Features** (designed to provide a realistic, complete Library Management System capable of demonstrating all five SOLID principles).

---

## 2. Confirmed Baseline Requirements

| ID | Requirement | Source |
|---|---|---|
| CR-01 | Desktop application built with **Java 26 (OpenJDK 26)**, **JavaFX (FXML + CSS)**, and **Maven** | Project Configuration |
| CR-02 | **PostgreSQL 16** database running in **Docker Compose** (`solid-library-postgres`) connected via **JDBC** | Project Configuration |
| CR-03 | Normalized relational schema with PKs, FKs, unique/NOT NULL constraints, indexes, and ACID transactions for borrowing/returning | Database Requirements |
| CR-04 | Real database-driven statistics and persistence (no hardcoded dashboard metrics or fake data replacing DB queries) | Strict Rules |
| CR-05 | Configurable fine calculation rules (not hardcoded across UI/business logic) | Functional & SOLID Prep |
| CR-06 | Initial implementation must preserve realistic, intentional, documented SOLID violations across **SRP, OCP, LSP, ISP, DIP** without premature final refactoring | Assignment Objectives |
| CR-07 | Automated tests using **JUnit 5** and **Mockito**, separating unit tests from integration tests | Testing Requirements |
| CR-08 | Initial UML diagrams (ER diagram & initial class diagram) and violation analysis documentation | Documentation Requirements |

---

## 3. Proposed Functional Features (Subject to Assignment Specification Review)

### 3.1 Authentication & User Accounts (Proposed)
- Login screen with username/password validation and hashed credential verification (`PBKDF2WithHmacSHA256`).
- Role-aware user accounts (`ADMIN`, `LIBRARIAN`) managed in Settings.

### 3.2 Dashboard (Proposed)
- Live PostgreSQL summary cards: Total Books, Available Copies, Borrowed Copies, Registered Members, Overdue Loans.
- Live category distribution chart (`PieChart`) and recent borrowing activity table.

### 3.3 Book & Copy Management (Proposed)
- Add, edit, and delete books (with destructive action confirmation).
- Search by title, ISBN, or author; filter by category.
- Normalized author and category lookup/creation.
- Manage physical copies (`book_copies`: `AVAILABLE`, `BORROWED`, `MAINTENANCE`, `LOST`) and reference-only book flag (`is_reference_only`).

### 3.4 Member Management (Proposed)
- Register, edit, and deactivate/delete library members.
- Search by member code, full name, email, or phone.
- View member details and borrowing history.

### 3.5 Borrowing & Return Management (Proposed)
- Issue available copies to active members inside a JDBC transaction (validates copy availability, reference-only restriction, member status, and max active loans limit).
- Record book returns inside a JDBC transaction (updates `loans`, `book_copies`, inserts `returns`, calculates overdue days, and assesses fines automatically).

### 3.6 Fine Management (Proposed)
- Identify overdue loans and view assessed fines (`UNPAID`, `PARTIAL`, `PAID`, `WAIVED`).
- Record full or partial fine payments (`fine_payments`) inside a transaction.
- Configurable fine calculation policies (`STANDARD`, `TIERED`, `GRACE_PERIOD`) driven by `library_settings`.

### 3.7 Reports & Settings (Proposed)
- Filterable reports (Book Inventory, Borrowing, Returns, Overdue Loans, Member Activity) with CSV export.
- Configurable library metadata, borrowing defaults (loan duration, max loans), fine rules, and staff user management.
