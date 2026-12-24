package com.library.service.contracts;

import com.library.model.BookReturn;
import com.library.model.Loan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * ISP-compliant contract dedicated strictly to borrowing and returning operations.
 */
public interface CirculationOperations {
    List<Loan> loadLoans(boolean activeOnly, boolean overdueOnly, String keyword);

    List<BookReturn> loadReturnHistory(String keyword);

    int issueLoan(int copyId, int memberId, Integer issuedByUserId,
                  LocalDate borrowDate, LocalDate dueDate);

    BigDecimal returnLoan(Loan loan, Integer receivedByUserId,
                          LocalDate returnDate, String conditionNotes);
}
