package com.library.service;

import com.library.database.DatabaseConnectionManager;
import com.library.model.Author;
import com.library.model.BookCopy;
import com.library.model.BookReturn;
import com.library.model.Category;
import com.library.model.DashboardStats;
import com.library.model.Fine;
import com.library.model.FinePayment;
import com.library.model.FinePolicyType;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.PhysicalBook;
import com.library.model.ReferenceBook;
import com.library.repository.BookRepository;
import com.library.repository.DashboardRepository;
import com.library.repository.FineRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.SettingsRepository;
import com.library.util.IsbnUtil;
import com.library.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Central application service coordinating books, members, loans, returns,
 * fines, dashboard stats, and CSV exports.
 * <p>
 * INTENTIONAL INITIAL DESIGN VIOLATIONS (for ICT 431-2 assignment):
 * <ul>
 *   <li><b>SRP Violation:</b> Combines catalog management, member validation,
 *       circulation transactions, fine assessment, reporting queries, and CSV file I/O
 *       inside a single service class with multiple reasons to change.</li>
 *   <li><b>DIP Violation:</b> Directly depends on and instantiates concrete PostgreSQL
 *       repositories and {@link DatabaseConnectionManager} instead of abstractions.</li>
 *   <li><b>ISP Violation:</b> Implements the fat {@link LibraryOperations} interface.</li>
 * </ul>
 */
public class LibraryManagementService implements LibraryOperations {

    private static final Logger LOGGER = LoggerFactory.getLogger(LibraryManagementService.class);

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final FineRepository fineRepository;
    private final SettingsRepository settingsRepository;
    private final DashboardRepository dashboardRepository;
    private final FineCalculator fineCalculator;

    /**
     * Default constructor directly instantiating concrete PostgreSQL dependencies (DIP violation).
     */
    public LibraryManagementService() {
        DatabaseConnectionManager connectionManager = new DatabaseConnectionManager();
        this.bookRepository = new BookRepository(connectionManager);
        this.memberRepository = new MemberRepository(connectionManager);
        this.loanRepository = new LoanRepository(connectionManager);
        this.fineRepository = new FineRepository(connectionManager);
        this.settingsRepository = new SettingsRepository(connectionManager);
        this.dashboardRepository = new DashboardRepository(connectionManager);
        this.fineCalculator = new FineCalculator();
    }

    /**
     * Constructor accepting concrete collaborators (allows Mockito testing while still violating DIP
     * because parameters are concrete PostgreSQL classes rather than interfaces).
     */
    public LibraryManagementService(BookRepository bookRepository,
                                    MemberRepository memberRepository,
                                    LoanRepository loanRepository,
                                    FineRepository fineRepository,
                                    SettingsRepository settingsRepository,
                                    DashboardRepository dashboardRepository,
                                    FineCalculator fineCalculator) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.fineRepository = fineRepository;
        this.settingsRepository = settingsRepository;
        this.dashboardRepository = dashboardRepository;
        this.fineCalculator = fineCalculator;
    }

    // ---- Dashboard & Reports ----

    public DashboardStats loadDashboardStats() {
        return dashboardRepository.loadDashboardStats();
    }

    public List<String[]> loadMemberActivityReport() {
        return dashboardRepository.loadMemberActivityReport();
    }

    // ---- Book Catalog ----

    @Override
    public List<PhysicalBook> searchBooks(String keyword, Integer categoryId) {
        return bookRepository.searchBooks(keyword, categoryId);
    }

    public List<Category> loadCategories() {
        return bookRepository.findAllCategories();
    }

    public List<Author> loadAuthors() {
        return bookRepository.findAllAuthors();
    }

    public String generateUniqueIsbn(String prefix) {
        return IsbnUtil.generateUniqueIsbn13(prefix, candidate -> bookRepository.existsByIsbn(candidate, null));
    }

    @Override
    public int registerBook(PhysicalBook book, String authorName, String categoryName, int initialCopies) {
        validateBookInput(book, authorName, categoryName, null);
        if (initialCopies < 1 || initialCopies > 100) {
            throw new IllegalArgumentException("Initial copies must be between 1 and 100.");
        }
        return bookRepository.createBookWithInitialCopies(book, authorName, categoryName, initialCopies);
    }

    public void updateBook(PhysicalBook book, String authorName, String categoryName) {
        if (book.getBookId() <= 0) {
            throw new IllegalArgumentException("Valid book ID is required.");
        }
        validateBookInput(book, authorName, categoryName, book.getBookId());
        bookRepository.updateBook(book, authorName, categoryName);
    }

    @Override
    public void deleteBook(int bookId) {
        if (bookId <= 0) {
            throw new IllegalArgumentException("Valid book ID is required.");
        }
        bookRepository.deleteBook(bookId);
    }

    public List<BookCopy> loadCopiesForBook(int bookId) {
        return bookRepository.findCopiesByBookId(bookId);
    }

    public List<BookCopy> loadAvailableCopies() {
        return bookRepository.findAvailableCopiesForBorrowing();
    }

    public void addCopy(int bookId, String copyCode, String shelfLocation) {
        ValidationUtil.requireNonBlank(copyCode, "Copy code");
        bookRepository.addCopy(bookId, copyCode, shelfLocation);
    }

    public void updateCopyStatus(int copyId, String status, String shelfLocation) {
        ValidationUtil.requireNonBlank(status, "Copy status");
        bookRepository.updateCopyStatus(copyId, status, shelfLocation);
    }

    public void deleteCopy(int copyId) {
        bookRepository.deleteCopy(copyId);
    }

    // ---- Member Management ----

    @Override
    public List<Member> searchMembers(String keyword, String statusFilter) {
        return memberRepository.searchMembers(keyword, statusFilter);
    }

    @Override
    public int registerMember(Member member) {
        validateMemberInput(member);
        if (ValidationUtil.isBlank(member.getMemberCode())) {
            member.setMemberCode(memberRepository.generateNextMemberCode());
        }
        if (member.getRegistrationDate() == null) {
            member.setRegistrationDate(LocalDate.now());
        }
        if (ValidationUtil.isBlank(member.getMembershipStatus())) {
            member.setMembershipStatus("ACTIVE");
        }
        return memberRepository.createMember(member);
    }

    public void updateMember(Member member) {
        if (member.getMemberId() <= 0) {
            throw new IllegalArgumentException("Valid member ID is required.");
        }
        validateMemberInput(member);
        memberRepository.updateMember(member);
    }

    public void deactivateMember(int memberId) {
        memberRepository.deactivateMember(memberId);
    }

    public void deleteMember(int memberId) {
        memberRepository.deleteMember(memberId);
    }

    public List<Loan> loadMemberBorrowingHistory(int memberId) {
        return memberRepository.findBorrowingHistory(memberId);
    }

    // ---- Borrowing & Returns ----

    public List<Loan> loadLoans(boolean activeOnly, boolean overdueOnly, String keyword) {
        return loanRepository.findLoans(activeOnly, overdueOnly, keyword);
    }

    public List<BookReturn> loadReturnHistory(String keyword) {
        return loanRepository.findReturnHistory(keyword);
    }

    /**
     * Validates book substitutability via {@link LibraryItem#borrow(String)} (triggers intentional
     * LSP violation when a {@link ReferenceBook} is encountered) and enforces borrowing limits.
     */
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

        // Check reference-only rule using the LSP-violating LibraryItem hierarchy
        bookRepository.findAvailableCopiesForBorrowing().stream()
                .filter(c -> c.getCopyId() == copyId)
                .findFirst()
                .ifPresent(copy -> bookRepository.findById(copy.getBookId()).ifPresent(book -> {
                    LibraryItem item = book.isReferenceOnly() ? new ReferenceBook(book) : book;
                    item.borrow(member.getMemberCode());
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

    // ---- Fine Management ----

    public List<Fine> loadFines(String statusFilter, String keyword) {
        return fineRepository.findFines(statusFilter, keyword);
    }

    public List<FinePayment> loadPaymentsForFine(int fineId) {
        return fineRepository.findPaymentsByFineId(fineId);
    }

    public void recordFinePayment(int fineId, BigDecimal amount, String method,
                                  Integer receivedByUserId, String notes) {
        if (fineId <= 0) {
            throw new IllegalArgumentException("Select a fine record first.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        String effectiveMethod = ValidationUtil.isBlank(method) ? "CASH" : method.trim().toUpperCase();
        fineRepository.recordPaymentTransactional(fineId, amount, effectiveMethod, receivedByUserId, notes);
    }

    public BigDecimal previewCurrentFine(Loan loan, LocalDate asOfDate) {
        if (loan == null) {
            return BigDecimal.ZERO;
        }
        int overdueDays = fineCalculator.calculateOverdueDays(loan.getDueDate(), asOfDate);
        Map<String, String> settings = settingsRepository.loadAllSettings();
        FinePolicyType policy = FinePolicyType.fromString(settings.get("fine.policy_type"));
        BigDecimal dailyRate = parseDecimalSetting(settings.get("fine.daily_rate"), BigDecimal.valueOf(1.50));
        int graceDays = parseIntSetting(settings.get("fine.grace_days"), 1);
        BigDecimal maxCap = parseDecimalSetting(settings.get("fine.max_fine_cap"), BigDecimal.valueOf(50.00));
        return fineCalculator.calculateFine(overdueDays, policy, dailyRate, graceDays, maxCap);
    }

    // ---- CSV Report Export (SRP violation: file export inside core service) ----

    @Override
    public void exportReportToCsv(Path outputPath, List<String> headers, List<String[]> rows) {
        if (outputPath == null) {
            throw new IllegalArgumentException("Output file path is required.");
        }
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write(toCsvLine(headers.toArray(new String[0])));
            writer.newLine();
            for (String[] row : rows) {
                writer.write(toCsvLine(row));
                writer.newLine();
            }
        } catch (IOException ex) {
            LOGGER.error("Failed to export CSV report to {}", outputPath, ex);
            throw new IllegalStateException("Could not write CSV file: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String sendOverdueNotification(Loan overdueLoan) {
        // Stubbed/delegated because notification formatting is unrelated to core CRUD (ISP symptom)
        return new OverdueReminderPrinter().sendOverdueNotification(overdueLoan);
    }

    private String toCsvLine(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String value = fields[i] != null ? fields[i] : "";
            sb.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        return sb.toString();
    }

    private void validateBookInput(PhysicalBook book, String authorName, String categoryName, Integer excludeBookId) {
        if (book == null) {
            throw new IllegalArgumentException("Book details are required.");
        }
        ValidationUtil.requireNonBlank(book.getTitle(), "Book title");
        String isbnError = IsbnUtil.validateWithMessage(book.getIsbn());
        if (isbnError != null) {
            throw new IllegalArgumentException(isbnError);
        }
        if (bookRepository.existsByIsbn(book.getIsbn(), excludeBookId)) {
            throw new IllegalArgumentException("A book with this ISBN already exists in the catalog.");
        }
        ValidationUtil.requireNonBlank(authorName, "Author");
        ValidationUtil.requireNonBlank(book.getPublisher(), "Publisher");
        ValidationUtil.requireNonBlank(categoryName, "Category");
        if (book.getPublicationYear() < 1450 || book.getPublicationYear() > LocalDate.now().getYear() + 1) {
            throw new IllegalArgumentException("Publication year is out of valid range.");
        }
    }

    private void validateMemberInput(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("Member details are required.");
        }
        ValidationUtil.requireNonBlank(member.getFullName(), "Full name");
        if (!ValidationUtil.isValidEmail(member.getEmail())) {
            throw new IllegalArgumentException("Please provide a valid email address.");
        }
        if (!ValidationUtil.isValidPhone(member.getPhone())) {
            throw new IllegalArgumentException("Please provide a valid phone number.");
        }
        ValidationUtil.requireNonBlank(member.getAddress(), "Address");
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
