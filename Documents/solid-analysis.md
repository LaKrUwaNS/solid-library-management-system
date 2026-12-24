# SOLID Principles Audit & Refactoring Plan

**Module:** ICT 431-2 – Object-Oriented Design Patterns and Principles  
**Project:** SOLID Principles Library Management System  
**Status:** Initial Implementation Preserved (Intentional Violations Documented)

---

## Summary of Intentional Initial Violations

| Principle | Primary Classes Involved | Violation Description | Planned Refactoring |
| :--- | :--- | :--- | :--- |
| **S – Single Responsibility (SRP)** | `LibraryManagementService` | Handles catalog CRUD, member validation, borrowing/return orchestration, fine assessment, reporting queries, and CSV file I/O in one class. | Split into `BookService`, `MemberService`, `CirculationService`, `FineService`, `ReportService`, and `CsvReportExporter`. |
| **O – Open/Closed (OCP)** | `FineCalculator` | Uses a `switch` statement over `FinePolicyType` (`STANDARD`, `TIERED`, `GRACE_PERIOD`). Adding a new fine rule requires editing `FineCalculator`. | Introduce a `FineCalculationStrategy` interface with separate classes (`StandardFineStrategy`, `TieredFineStrategy`, `GracePeriodFineStrategy`). |
| **L – Liskov Substitution (LSP)** | `LibraryItem`, `PhysicalBook`, `ReferenceBook` | `ReferenceBook` extends `PhysicalBook` / `LibraryItem` and overrides `borrow(String)` to throw `UnsupportedOperationException`, breaking substitutability. | Move `borrow()` to a `Borrowable` interface implemented only by borrowable items; keep `LibraryItem` for shared catalog metadata. |
| **I – Interface Segregation (ISP)** | `LibraryOperations`, `OverdueReminderPrinter` | `LibraryOperations` bundles catalog, member, loan, return, CSV export, and notification methods. `OverdueReminderPrinter` is forced to throw `UnsupportedOperationException` for 8 unrelated methods. | Segregate into `CatalogOperations`, `MemberOperations`, `CirculationOperations`, `ReportExporter`, and `OverdueNotifier`. |
| **D – Dependency Inversion (DIP)** | `LibraryManagementService`, `AuthService`, `SettingsService` | High-level services directly depend on and instantiate concrete JDBC classes (`BookRepository`, `MemberRepository`, `DatabaseConnectionManager`, etc.). | Introduce repository interfaces and `ConnectionProvider` abstraction; inject dependencies via constructors from a composition root. |

---

## Why These Violations Matter

- **Maintainability (SRP):** A change to CSV formatting forces recompilation and regression risk in borrowing/return business logic.
- **Extensibility (OCP):** Every new university fine policy requires modifying tested conditional logic in `FineCalculator`.
- **Reliability (LSP):** Any caller iterating over `List<LibraryItem>` and calling `borrow()` risks unexpected `UnsupportedOperationException` at runtime.
- **Usability (ISP):** Narrow clients like `OverdueReminderPrinter` carry dead stub methods and misleading contracts.
- **Testability (DIP):** Replacing PostgreSQL with another data source or in-memory store requires changing constructors and fields inside services.

---

## Refactoring Roadmap (Final Stage)

The intentional violations above are **preserved in the current initial implementation** to satisfy the academic before-and-after requirement. The final stage will apply each refactoring cleanly and record updated UML diagrams in `docs/final-design/`.
