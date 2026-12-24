# Object-Oriented Programming (OOP) Concept Audit

**Module:** ICT 431-2 – Object-Oriented Design Patterns and Principles  
**Project:** SOLID Principles Library Management System  
**Scope:** Static audit of the actual initial implementation under `src/main/java/com/library/`.

---

## Summary Matrix

| OOP Concept | Classes Involved | Actual Implementation | Evidence in Code | Status |
| :--- | :--- | :--- | :--- | :--- |
| **Encapsulation** | `User`, `Member`, `LibraryItem`, `PhysicalBook`, `ReferenceBook`, `BookCopy`, `Loan`, `Fine`, `FinePayment`, `DatabaseConfig` | Private fields with controlled getters/setters; `PasswordHasher`, `ValidationUtil`, and `IsbnUtil` protect invariants; `Fine.getRemainingBalance()` and `Loan.getOverdueDays()` compute derived state safely. | `Fine.java` (`getRemainingBalance()`), `Loan.java` (`isOverdue()`, `getOverdueDays()`), `DatabaseConfig.java` (immutable final fields) | **Properly implemented** (note: entity setters currently allow unrestricted field mutation; service-layer validation guards persistence) |
| **Abstraction** | `LibraryItem`, `LibraryOperations`, `DatabaseConnectionManager`, Repository layer | `LibraryItem` abstracts shared catalog attributes and `borrow(String)`. `LibraryOperations` defines a service contract. Repositories hide JDBC/SQL behind typed Java methods. | `LibraryItem.java`, `LibraryOperations.java`, `BookRepository.java`, `LoanRepository.java` | **Partially implemented** (intentional broad `LibraryOperations` and concrete repository dependencies for SOLID demo) |
| **Inheritance** | `LibraryItem` → `PhysicalBook` → `ReferenceBook` | `PhysicalBook extends LibraryItem` reuses `itemId`, `title`, `categoryName`, `referenceOnly`. `ReferenceBook extends PhysicalBook` overrides `borrow(String)` to disallow checkout. | `LibraryItem.java`, `PhysicalBook.java`, `ReferenceBook.java` | **Partially implemented** (intentional **LSP violation** in `ReferenceBook.borrow()` for assignment demonstration) |
| **Polymorphism** | `LibraryItem`, `PhysicalBook`, `ReferenceBook`, `LibraryOperations` | Runtime dispatch via `LibraryItem item = book.isReferenceOnly() ? new ReferenceBook(book) : book; item.borrow(member.getMemberCode());` and `LibraryOperations` implementations. | `LibraryManagementService.java` (`issueLoan`), `OverdueReminderPrinter.java` | **Properly implemented** |
| **Composition** | `Loan` / `BookReturn`, `Fine` / `FinePayment`, `PhysicalBook` / `BookCopy` | At the database/domain lifecycle level, `book_copies` cascade-delete with `books`, `returns` and `fines` depend on `loans`, and `fine_payments` settle `fines`. In Java, models store foreign-key IDs and display fields rather than owning nested object lists. | `01_schema.sql`, `LoanRepository.java`, `FineRepository.java` | **Partially implemented** (relational composition enforced in PostgreSQL; Java DTOs flatten IDs for TableView binding) |
| **Aggregation** | `Category` & `PhysicalBook`, `Author` & `PhysicalBook` | Authors and categories exist independently of individual books and are referenced via `author_id` / `category_id`. | `BookRepository.java` (`getOrCreateAuthor`, `getOrCreateCategory`), `01_schema.sql` (`ON DELETE RESTRICT`) | **Properly implemented** |
| **Association** | `Member` & `Loan`, `User` & `Role`, `Loan` & `User` | Independent entities linked by foreign keys and cardinality (`1..*` Member to Loan; `1..*` Role to User; `0..*` Loan issued by User). | `01_schema.sql`, `Loan.java` (`memberId`, `issuedByUserId`), `User.java` (`roleId`, `roleName`) | **Properly implemented** |
| **Other OOP Features** | All packages | Constructors, `this`/`super`, `enum FinePolicyType`, `static final` utilities (`IsbnUtil`, `PasswordHasher`, `ValidationUtil`, `LogoView`), custom `DataAccessException`, generics (`List<T>`, `Optional<T>`, `Map<K,V>`), JavaFX `Task<T>`. | `IsbnUtil.java`, `FinePolicyType.java`, `DataAccessException.java`, `SessionManager.java` | **Properly implemented** |

---

## Detailed Notes & Planned Improvements

1. **Encapsulation:** Consider adding constructor-level invariants or domain methods (e.g., `Loan.markReturned()`, `Fine.applyPayment(BigDecimal)`) in the refactored version so invalid state transitions are rejected directly by the model.
2. **Inheritance & Polymorphism (LSP):** In the final refactoring, separate `Borrowable` capability from non-borrowable `ReferenceBook` items so no subclass throws `UnsupportedOperationException` on an inherited method.
3. **Abstraction (ISP & DIP):** Split `LibraryOperations` into focused interfaces and introduce repository interfaces so `LibraryManagementService` no longer depends directly on concrete JDBC classes.
