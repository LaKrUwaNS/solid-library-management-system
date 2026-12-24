# Stage 1 – Single Responsibility Principle (SRP)

- **Responsible Member:** Member 1 (`[Student Name]`, `[Student ID]`)
- **Intermediate Diagram:** `../diagrams/01-srp.puml`

## Initial Problem (Before-SOLID)
`LibraryManagementService` in `src/main/java/com/library/service/LibraryManagementService.java` handled book catalog CRUD, member validation, borrowing/returning transactions, fine assessment/payments, dashboard reporting queries, CSV file I/O (`exportReportToCsv`), and overdue notifications. Any change to CSV formatting, fine rules, or catalog validation required editing the same class.

## Refactoring Approach
Decomposed the monolithic service inside `after-solid/src/main/java/com/library/service/` into focused classes:
- `BookService` — catalog & physical copy management
- `MemberService` — member lifecycle & validation
- `CirculationService` — borrowing & return workflows
- `FineService` — fine queries, previews, and payment recording
- `ReportService` — dashboard & member activity reports
- `CsvReportExporter` — RFC-style CSV file export
- `NotificationService` — overdue reminder delegation

`LibraryManagementService` was reduced to a thin compatibility façade with zero business logic or SQL.

## Verification
- Verified by `SolidRefactoringTest.srpCsvReportExporterWritesEscapedCsv` and `LibraryManagementServiceTest`.
