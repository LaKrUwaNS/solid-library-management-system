package com.library.service;

import com.library.model.BookReturn;
import com.library.model.Borrowable;
import com.library.model.FinePolicyType;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.ReferenceBook;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.SettingsRepository;
import com.library.service.contracts.CirculationOperations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * SRP service dedicated to borrowing and returning books.
 * Uses LSP-compliant {@link Borrowable} capability checking rather than catching
 * {@code UnsupportedOperationException} from non-borrowable items.
 */
public class CirculationService implements CirculationOperations {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final SettingsRepository settingsRepository;
    private final FineCalculator fineCalculator;

    public CirculationService(BookRepository bookRepository,
                              MemberRepository memberRepository,
                              LoanRepository loanRepository,
                              SettingsRepository settingsRepository,
                              FineCalculator fineCalculator) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.settingsRepository = settingsRepository;
        this.fineCalculator = fineCalculator;
    }

    @Override
    public List<Loan> loadLoans(boolean activeOnly, boolean overdueOnly, String keyword) {
        return loanRepository.findLoans(activeOnly, overdueOnly, keyword);
    }

    @Override
    public List<BookReturn> loadReturnHistory(String keyword) {
        return loanRepository.findReturnHistory(keyword);
    }

    @Override
    public int issueLoan(int copyId, int memberId, Integer issuedByUserId,
                         LocalDate borrowDate, LocalDate dueDate) {
        if (copyId <= 0 || memberId <= 0) {
            throw new IllegalArgumentException("Both a book copy and a member must be selected.");
        }
        if (borrowDate == null || dueDate == null) {
            throw new IllegalArgumentException("Borrow date and due date are required.");
        }
        if (dueDate.isBefore(borrowDate)) {
            throw new IllegalArgumentException("Due date cannot be earlier than borrow date.");
        }

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Selected member does not exist."));
        if (!"ACTIVE".equalsIgnoreCase(member.getMembershipStatus())) {
            throw new IllegalStateException("Member '" + member.getFullName() + "' is not ACTIVE.");
        }

        Map<String, String> settings = settingsRepository.loadAllSettings();
        int maxLoans = parseIntSetting(settings.get("borrowing.max_active_loans_per_member"), 5);
        int currentLoans = loanRepository.countActiveLoansByMember(memberId);
        if (currentLoans >= maxLoans) {
            throw new IllegalStateException(
                    "Member has reached the maximum active loan limit (" + maxLoans + ").");
        }

        // LSP-compliant check: verify Borrowable capability explicitly instead of calling borrow() on ReferenceBook
        bookRepository.findAvailableCopiesForBorrowing().stream()
                .filter(c -> c.getCopyId() == copyId)
                .findFirst()
                .ifPresent(copy -> bookRepository.findById(copy.getBookId()).ifPresent(book -> {
                    LibraryItem item = book.isReferenceOnly() ? new ReferenceBook(book) : book;
                    if (!(item instanceof Borrowable borrowable)) {
                        throw new IllegalStateException(
                                "Reference-only item '" + item.getTitle() + "' cannot be borrowed.");
                    }
                    borrowable.borrow(member.getMemberCode());
                }));

        return loanRepository.issueLoanTransactional(copyId, memberId, issuedByUserId, borrowDate, dueDate);
    }

    @Override
    public BigDecimal returnLoan(Loan loan, Integer receivedByUserId, LocalDate returnDate, String conditionNotes) {
        if (loan == null || loan.getLoanId() <= 0) {
            throw new IllegalArgumentException("Select an active loan to return.");
        }
        if (returnDate == null) {
            throw new IllegalArgumentException("Return date is required.");
        }

        int overdueDays = fineCalculator.calculateOverdueDays(loan.getDueDate(), returnDate);
        Map<String, String> settings = settingsRepository.loadAllSettings();

        FinePolicyType policy = FinePolicyType.fromString(settings.get("fine.policy_type"));
        BigDecimal dailyRate = parseDecimalSetting(settings.get("fine.daily_rate"), BigDecimal.valueOf(1.50));
        int graceDays = parseIntSetting(settings.get("fine.grace_days"), 1);
        BigDecimal maxCap = parseDecimalSetting(settings.get("fine.max_fine_cap"), BigDecimal.valueOf(50.00));

        BigDecimal fineAmount = fineCalculator.calculateFine(overdueDays, policy, dailyRate, graceDays, maxCap);
        loanRepository.returnLoanTransactional(
                loan.getLoanId(),
                receivedByUserId,
                returnDate,
                overdueDays,
                fineAmount,
                policy.name(),
                conditionNotes
        );
        return fineAmount;
    }

    private int parseIntSetting(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private BigDecimal parseDecimalSetting(String raw, BigDecimal fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
