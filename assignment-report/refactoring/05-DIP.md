# Stage 5 – Dependency Inversion Principle (DIP)

- **Responsible Member:** Member 5 (`[Student Name]`, `[Student ID]`)
- **Intermediate Diagram:** `../diagrams/05-dip.puml`

## Initial Problem (Before-SOLID)
High-level classes such as `LibraryManagementService`, `AdminBootstrap`, `AuthService`, and `SettingsService` directly instantiated or depended on concrete `DatabaseConnectionManager` and concrete notification classes inside their constructors.

## Refactoring Approach
In `after-solid/`:
- Added `ConnectionProvider` interface (`com.library.database.ConnectionProvider`), implemented by `DatabaseConnectionManager`.
- Updated `AdminBootstrap` to depend on `ConnectionProvider`.
- Updated `NotificationService` to accept `OverdueNotifier` via constructor injection.
- Created `ApplicationContext` as the composition root assembling all repositories, strategies, exporters, notifiers, and SRP services via constructor injection.

## Verification
- Verified by `SolidDemoRunner` and `SolidRefactoringTest.ispAndDipAllowInjectingFocusedOverdueNotifier`.
