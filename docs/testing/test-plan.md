# Test Plan – SOLID Principles Library Management System

## 1. Scope
Verify core domain utilities, service business rules, database schema constraints, JavaFX UI wiring, and intentional SOLID violation behaviours.

## 2. Test Levels
- **Unit Tests (JUnit 5 + Mockito):** Fast, isolated tests under `src/test/java/com/library/` with zero external database dependency.
- **Static & Build Verification:** Maven compilation (`javac --release 26`), FXML/CSS resource copying, and Surefire execution via `mvn -B clean test`.
- **Database Verification:** Live Docker PostgreSQL 16 schema, constraint, and clean-seed verification.
- **Manual GUI / End-to-End Verification:** Interactive verification via `mvn javafx:run` against PostgreSQL.

## 3. Environment
- **JDK:** OpenJDK `26.0.2.1`
- **Build Tool:** Apache Maven `3.9.16`
- **Database:** PostgreSQL `16-alpine` (Docker container `solid-library-postgres`)
- **Frameworks:** JavaFX `27.0.1.1`, JUnit Jupiter `5.14.5`, Mockito `5.25.0`, SLF4J `2.0.20`
