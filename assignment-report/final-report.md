# Final Assignment Report — SOLID Principles Library Management System

**University:** University of Uva Wellassa, Sri Lanka  
**Faculty:** Faculty of Technological Studies  
**Department:** Information and Communication Technology  
**Course:** ICT 431-2 – Object Oriented Design Patterns and Principles  
**Assignment:** Group Project – Library Management System  
**Submission Deadline:** 25 December 2026, 1:00 PM  
**Group Name:** `[Insert Group Name]`

---

## Group Member Allocation Table

| Student Name | Student ID | Assigned SOLID Principle | Report Contribution | Signature |
| :--- | :--- | :--- | :--- | :--- |
| `[Member 1 Name]` | `[UWU/ICT/XX/XXX]` | S – Single Responsibility Principle (SRP) | Section 3.1, `01-SRP.md`, `01-srp.puml` | |
| `[Member 2 Name]` | `[UWU/ICT/XX/XXX]` | O – Open/Closed Principle (OCP) | Section 3.2, `02-OCP.md`, `02-ocp.puml` | |
| `[Member 3 Name]` | `[UWU/ICT/XX/XXX]` | L – Liskov Substitution Principle (LSP) | Section 3.3, `03-LSP.md`, `03-lsp.puml` | |
| `[Member 4 Name]` | `[UWU/ICT/XX/XXX]` | I – Interface Segregation Principle (ISP) | Section 3.4, `04-ISP.md`, `04-isp.puml` | |
| `[Member 5 Name]` | `[UWU/ICT/XX/XXX]` | D – Dependency Inversion Principle (DIP) | Section 3.5, `05-DIP.md`, `05-dip.puml` | |

---

## Table of Contents
1. Executive Summary / Introduction
2. Initial System Design (Before SOLID Application)
3. Step-by-Step Refactoring per SOLID Principle
4. Final SOLID-Compliant System Architecture
5. Group Member Self-Evaluation & Presentation Defense Sheet
6. Conclusion & Lessons Learned
7. References / Bibliography

---

## 1. Executive Summary / Introduction
This project delivers a desktop **Library Management System** built with **OpenJDK 26**, **JavaFX 27 (FXML + CSS)**, **Maven**, **PostgreSQL 16 (Docker Compose)**, **JDBC**, **JUnit 5**, and **Mockito**. The repository preserves the original **Before-SOLID** implementation at the root (`src/`) alongside the fully refactored **After-SOLID** application (`after-solid/`).

---

## 2. Initial System Design (Before SOLID Application)
### 2.1 Problem Description & Business Domain
Libraries need to manage books, physical copies, members, borrowing, returns, overdue fines, staff accounts, and reporting reliably against a normalized relational database.

### 2.2 Initial Class Diagram
See editable PlantUML diagram: [00-before-solid.puml](diagrams/00-before-solid.puml)

### 2.3 Initial Java Source Code & Flaw Identification
- **SRP:** `LibraryManagementService` combines catalog, members, circulation, fines, reporting, CSV export, and notifications.
- **OCP:** `FineCalculator` uses a `switch` over `FinePolicyType`.
- **LSP:** `ReferenceBook` extends `PhysicalBook` / `LibraryItem` and throws `UnsupportedOperationException` on `borrow()`.
- **ISP:** `LibraryOperations` forces `OverdueReminderPrinter` to stub 8 unrelated methods.
- **DIP:** High-level services instantiate `new DatabaseConnectionManager()` and concrete dependencies directly.

---

## 3. Step-by-Step Refactoring per SOLID Principle
Detailed stage write-ups and intermediate UML diagrams:
- **3.1 SRP — Lead: Member 1:** [01-SRP.md](refactoring/01-SRP.md) | [01-srp.puml](diagrams/01-srp.puml)
- **3.2 OCP — Lead: Member 2:** [02-OCP.md](refactoring/02-OCP.md) | [02-ocp.puml](diagrams/02-ocp.puml)
- **3.3 LSP — Lead: Member 3:** [03-LSP.md](refactoring/03-LSP.md) | [03-lsp.puml](diagrams/03-lsp.puml)
- **3.4 ISP — Lead: Member 4:** [04-ISP.md](refactoring/04-ISP.md) | [04-isp.puml](diagrams/04-isp.puml)
- **3.5 DIP — Lead: Member 5:** [05-DIP.md](refactoring/05-DIP.md) | [05-dip.puml](diagrams/05-dip.puml)

---

## 4. Final SOLID-Compliant System Architecture
### 4.1 Final Class Diagram (After Refactoring)
See [06-final-after-solid.puml](diagrams/06-final-after-solid.puml).

### 4.2 Complete Refactored Java Source Code
Located in `after-solid/src/main/java/com/library/`.

### 4.3 Demonstration & Test Output
Console demonstration runner: `after-solid/src/main/java/com/library/SolidDemoRunner.java`  
JavaFX desktop launcher: `after-solid/src/main/java/com/library/Main.java` (`mvn javafx:run` inside `after-solid/`)

Sample output from `SolidDemoRunner`:
```text
=== ICT 431-2 After-SOLID Architecture Demonstration ===
[OCP] 10 days overdue @ $2.00:
      STANDARD       = $20.00
      TIERED         = $23.00
      GRACE_PERIOD(2)= $16.00
      HALF_RATE_PROMO= $10.00
[LSP] Clean Architecture -> Book 'Clean Architecture' authorized for loan to member MEM-2026-001
      CLRS Algorithms -> In-library reference only (no UnsupportedOperationException)
[ISP] REMINDER: Member Amaya Perera (MEM-2026-001) has overdue copy CA-001 ('Clean Architecture')
[DIP] ApplicationContext injects ConnectionProvider, repositories, FinePolicyRegistry, ReportExporter, and OverdueNotifier.
```

---

## 5. Group Member Self-Evaluation & Presentation Defense Sheet

| Member | Principle | Classes Created/Modified | Main Design Decision | Test Responsibility | Viva Questions to Prepare |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Member 1 `[Name]` | SRP | `BookService`, `MemberService`, `CirculationService`, `FineService`, `ReportService`, `CsvReportExporter`, `NotificationService` | Separate business domains from CSV I/O and notifications | `srpCsvReportExporterWritesEscapedCsv` | Why was `LibraryManagementService` a god class? |
| Member 2 `[Name]` | OCP | `FineCalculationStrategy`, `StandardFineStrategy`, `TieredFineStrategy`, `GracePeriodFineStrategy`, `FinePolicyRegistry` | Strategy Pattern + registry instead of `switch` | `FineCalculatorTest`, OCP strategy test | How do you add a new fine rule without editing `FineCalculator`? |
| Member 3 `[Name]` | LSP | `Borrowable`, `LibraryItem`, `PhysicalBook`, `ReferenceBook` | Capability interface instead of `UnsupportedOperationException` | LSP substitutability test | Why shouldn't `ReferenceBook` extend `PhysicalBook`? |
| Member 4 `[Name]` | ISP | `CatalogOperations`, `MemberOperations`, `CirculationOperations`, `ReportExporter`, `OverdueNotifier`, `OverdueReminderPrinter` | Focused contracts per client | ISP notifier mock test | Why did `OverdueReminderPrinter` violate ISP? |
| Member 5 `[Name]` | DIP | `ConnectionProvider`, `ApplicationContext`, `AdminBootstrap`, `NotificationService` | Constructor injection + composition root | DIP/Mockito tests | How does `ApplicationContext` decouple services from PostgreSQL? |

---

## 6. Conclusion & Lessons Learned
Applying all five SOLID principles transformed a tightly coupled single-service application into a modular, extensible, and easily testable JavaFX + PostgreSQL architecture while preserving 100% of existing business functionality. Key remaining improvements include introducing full repository interfaces for every JDBC class and adding automated PostgreSQL integration tests in an isolated test schema.

---

## 7. References / Bibliography
1. R. C. Martin, *Clean Architecture: A Craftsman's Guide to Software Structure and Design*, Pearson, 2017.
2. E. Gamma, R. Helm, R. Johnson, and J. Vlissides, *Design Patterns: Elements of Reusable Object-Oriented Software*, Addison-Wesley, 1994.
3. OpenJFX Project, "JavaFX Documentation," [Online]. Available: https://openjfx.io/
4. PostgreSQL Global Development Group, "PostgreSQL 16 Documentation," [Online]. Available: https://www.postgresql.org/docs/16/
5. JUnit Team, "JUnit 5 User Guide," [Online]. Available: https://junit.org/junit5/docs/current/user-guide/
