# Stage 3 – Liskov Substitution Principle (LSP)

- **Responsible Member:** Member 3 (`[Student Name]`, `[Student ID]`)
- **Intermediate Diagram:** `../diagrams/03-lsp.puml`

## Initial Problem (Before-SOLID)
In `src/main/java/com/library/model/`, `LibraryItem` declared `abstract borrow(String memberCode)`. `ReferenceBook` extended `PhysicalBook` → `LibraryItem` and overrode `borrow()` to throw `UnsupportedOperationException`, breaking behavioral substitutability.

## Refactoring Approach
In `after-solid/src/main/java/com/library/model/`:
- Removed `borrow(String)` from `LibraryItem` so it represents shared catalog metadata only.
- Introduced `Borrowable` interface (`canBorrow()`, `borrow(String)`).
- `PhysicalBook extends LibraryItem implements Borrowable`.
- `ReferenceBook extends LibraryItem` directly (does **not** implement `Borrowable` and never throws `UnsupportedOperationException`).
- `CirculationService` checks `if (!(item instanceof Borrowable borrowable))` before lending.

## Verification
- Verified by `SolidRefactoringTest.lspSeparatesBorrowableFromReferenceBook` and `LibraryManagementServiceTest.referenceBookBlockedGracefullyByBorrowableCapabilityCheck`.
