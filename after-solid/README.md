# SOLID Library Management System — After-SOLID (Final Application)

This directory contains the **refactored, SOLID-compliant** Java 26 + JavaFX 27 + PostgreSQL 16 Library Management System for **ICT 431-2 – Object Oriented Design Patterns and Principles**.

The original **Before-SOLID** implementation is preserved untouched in the parent repository root (`../src/`).

## Build & Run

```powershell
# Run unit tests and package JAR
mvn clean package

# Run the JavaFX desktop application (requires Docker PostgreSQL)
mvn javafx:run

# Run the standalone SOLID console demonstration (no DB/GUI needed)
java -cp "target/classes;<path-to-slf4j-jars>" com.library.SolidDemoRunner
```

## Key SOLID Refactorings
- **SRP:** `BookService`, `MemberService`, `CirculationService`, `FineService`, `ReportService`, `CsvReportExporter`, `NotificationService`
- **OCP:** `FineCalculationStrategy` + `StandardFineStrategy`, `TieredFineStrategy`, `GracePeriodFineStrategy`, `FinePolicyRegistry`
- **LSP:** `Borrowable` interface separated from `LibraryItem` (`ReferenceBook` no longer throws `UnsupportedOperationException`)
- **ISP:** `CatalogOperations`, `MemberOperations`, `CirculationOperations`, `ReportExporter`, `OverdueNotifier`
- **DIP:** `ConnectionProvider` + `ApplicationContext` composition root with constructor injection
