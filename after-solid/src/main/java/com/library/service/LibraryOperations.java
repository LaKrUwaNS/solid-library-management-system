package com.library.service;

import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.PhysicalBook;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Overly broad service contract combining catalog, member, circulation,
 * reporting, and notification responsibilities.
 * <p>
 * INTENTIONAL INITIAL ISP VIOLATION:
 * Clients that only need a subset of functionality (such as {@link OverdueReminderPrinter})
 * are forced to depend on and stub out unrelated methods.
 */
public interface LibraryOperations {

    List<PhysicalBook> searchBooks(String keyword, Integer categoryId);

    int registerBook(PhysicalBook book, String authorName, String categoryName, int initialCopies);

    void deleteBook(int bookId);

    List<Member> searchMembers(String keyword, String statusFilter);

    int registerMember(Member member);

    int issueLoan(int copyId, int memberId, Integer issuedByUserId, LocalDate borrowDate, LocalDate dueDate);

    BigDecimal returnLoan(Loan loan, Integer receivedByUserId, LocalDate returnDate, String conditionNotes);

    void exportReportToCsv(Path outputPath, List<String> headers, List<String[]> rows);

    String sendOverdueNotification(Loan overdueLoan);
}
