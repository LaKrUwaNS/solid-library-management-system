# Stage 4 – Interface Segregation Principle (ISP)

- **Responsible Member:** Member 4 (`[Student Name]`, `[Student ID]`)
- **Intermediate Diagram:** `../diagrams/04-isp.puml`

## Initial Problem (Before-SOLID)
`LibraryOperations` in `src/main/java/com/library/service/LibraryOperations.java` bundled 9 unrelated methods (books, members, loans, returns, CSV export, notifications). `OverdueReminderPrinter` was forced to implement 8 unrelated methods by throwing `UnsupportedOperationException`.

## Refactoring Approach
Split into focused contracts under `after-solid/src/main/java/com/library/service/contracts/`:
- `CatalogOperations` → implemented by `BookService`
- `MemberOperations` → implemented by `MemberService`
- `CirculationOperations` → implemented by `CirculationService`
- `ReportExporter` → implemented by `CsvReportExporter`
- `OverdueNotifier` → implemented solely by `OverdueReminderPrinter`

No implementing class contains dead stub methods.

## Verification
- Verified by `SolidRefactoringTest.ispAndDipAllowInjectingFocusedOverdueNotifier`.
