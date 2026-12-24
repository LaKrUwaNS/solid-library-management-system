package com.library.service;

import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.PhysicalBook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Formats overdue reminder messages for members.
 * <p>
 * INTENTIONAL INITIAL ISP VIOLATION:
 * Implements the fat {@link LibraryOperations} interface solely for
 * {@link #sendOverdueNotification(Loan)}, forcing all unrelated catalog,
 * member, loan, and CSV export methods to throw {@link UnsupportedOperationException}.
 */
public class OverdueReminderPrinter implements LibraryOperations {

    private static final Logger LOGGER = LoggerFactory.getLogger(OverdueReminderPrinter.class);

    @Override
    public String sendOverdueNotification(Loan overdueLoan) {
        if (overdueLoan == null) {
            throw new IllegalArgumentException("Loan is required.");
        }
        String message = String.format(
                "REMINDER: Member %s (%s) has overdue copy %s ('%s'), due %s (%d day(s) overdue).",
                overdueLoan.getMemberName(),
                overdueLoan.getMemberCode(),
                overdueLoan.getCopyCode(),
                overdueLoan.getBookTitle(),
                overdueLoan.getDueDate(),
                overdueLoan.getOverdueDays()
        );
        LOGGER.info(message);
        return message;
    }

    @Override
    public List<PhysicalBook> searchBooks(String keyword, Integer categoryId) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not manage book catalog.");
    }

    @Override
    public int registerBook(PhysicalBook book, String authorName, String categoryName, int initialCopies) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not register books.");
    }

    @Override
    public void deleteBook(int bookId) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not delete books.");
    }

    @Override
    public List<Member> searchMembers(String keyword, String statusFilter) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not search members.");
    }

    @Override
    public int registerMember(Member member) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not register members.");
    }

    @Override
    public int issueLoan(int copyId, int memberId, Integer issuedByUserId, LocalDate borrowDate, LocalDate dueDate) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not issue loans.");
    }

    @Override
    public BigDecimal returnLoan(Loan loan, Integer receivedByUserId, LocalDate returnDate, String conditionNotes) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not process returns.");
    }

    @Override
    public void exportReportToCsv(Path outputPath, List<String> headers, List<String[]> rows) {
        throw new UnsupportedOperationException("OverdueReminderPrinter does not export CSV reports.");
    }
}
