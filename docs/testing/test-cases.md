# Test Cases – SOLID Principles Library Management System

| Test ID | Module | Test Scenario | Preconditions | Test Steps | Expected Result | Actual Result | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| TC-01 | ISBN | Normalize hyphens and spaces | None | Call `IsbnUtil.normalize("978-0-1344-9416-6")` | Returns `"9780134494166"` | Returned `"9780134494166"` | Pass |
| TC-02 | ISBN | Calculate ISBN-13 check digit | None | Call `IsbnUtil.calculateCheckDigit("978013449416")` | Returns `6` | Returned `6` | Pass |
| TC-03 | ISBN | Validate valid/invalid ISBN-13 | None | Test valid `978` ISBN, bad prefix `977`, short input, bad check digit | Valid passes; invalid rejected with message | Matched expected | Pass |
| TC-04 | ISBN | Generate unique ISBN-13 | None | Call `generateUniqueIsbn13("978", seen::contains)` | Generates checksum-valid non-duplicate candidate | Matched expected | Pass |
| TC-05 | Fines | Overdue day calculation | None | Compare due date vs. earlier, equal, and later return dates | `0`, `0`, and `5` days respectively | Matched expected | Pass |
| TC-06 | Fines | Standard fine calculation | None | 4 overdue days, `1.50` rate, `STANDARD` | `$6.00` | `$6.00` | Pass |
| TC-07 | Fines | Tiered fine calculation | None | 10 overdue days, `2.00` rate, `TIERED` | `$23.00` | `$23.00` | Pass |
| TC-08 | Fines | Grace period calculation | None | 2 and 5 overdue days with 2 grace days | `$0.00` and `$6.00` | Matched expected | Pass |
| TC-09 | Fines | Maximum fine cap | None | 100 overdue days, `2.00` rate, `25.00` cap | `$25.00` | `$25.00` | Pass |
| TC-10 | Security | PBKDF2 hash & verify | None | Hash password, verify correct and wrong passwords | Correct passes; wrong fails; salts differ | Matched expected | Pass |
| TC-11 | Books | Reject duplicate ISBN | Mocked `existsByIsbn=true` | Call `registerBook` with existing ISBN | Throws `IllegalArgumentException` | Threw exception | Pass |
| TC-12 | Borrowing | Block inactive member | Mocked `INACTIVE` member | Call `issueLoan` | Throws `IllegalStateException` | Threw exception | Pass |
| TC-13 | Borrowing | Enforce max active loans | Mocked count = limit | Call `issueLoan` | Throws `IllegalStateException` | Threw exception | Pass |
| TC-14 | LSP | Reference book checkout | Mocked `referenceOnly=true` | Call `issueLoan` | Throws `UnsupportedOperationException` | Threw exception | Pass |
| TC-15 | Database | Clean seed verification | Docker PostgreSQL running | Query row counts after cleanup | `users=1` (`admin`), `roles=2`, business tables `0` | Matched expected | Pass |
| TC-16 | UI / E2E | Full interactive walkthrough | App launched via `mvn javafx:run` | Test all 9 screens interactively | All flows persist to PostgreSQL | Pending manual desktop run | Not Tested |
