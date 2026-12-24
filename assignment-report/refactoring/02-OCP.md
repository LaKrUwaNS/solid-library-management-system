# Stage 2 – Open/Closed Principle (OCP)

- **Responsible Member:** Member 2 (`[Student Name]`, `[Student ID]`)
- **Intermediate Diagram:** `../diagrams/02-ocp.puml`

## Initial Problem (Before-SOLID)
`FineCalculator.calculateFine(...)` in `src/main/java/com/library/service/FineCalculator.java` used a `switch` statement over `FinePolicyType` (`STANDARD`, `TIERED`, `GRACE_PERIOD`). Introducing any new fine policy forced modification of `FineCalculator`.

## Refactoring Approach
Created package `com.library.service.fine` in `after-solid/`:
- `FineCalculationStrategy` interface
- `StandardFineStrategy`
- `TieredFineStrategy`
- `GracePeriodFineStrategy`
- `FinePolicyRegistry`

`FineCalculator` now delegates calculation to the strategy resolved by `FinePolicyRegistry`. New policies (such as `HALF_RATE_PROMO` demonstrated in `SolidDemoRunner`) can be registered at runtime without editing `FineCalculator`.

## Verification
- Verified by `FineCalculatorTest` (5/5) and `SolidRefactoringTest.ocpAllowsRegisteringNewFineStrategyWithoutModifyingCalculator`.
