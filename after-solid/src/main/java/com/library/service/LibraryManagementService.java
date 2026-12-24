package com.library.service;

import com.library.model.Author;
import com.library.model.BookCopy;
import com.library.model.BookReturn;
import com.library.model.Category;
import com.library.model.DashboardStats;
import com.library.model.Fine;
import com.library.model.FinePayment;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.PhysicalBook;
import com.library.repository.BookRepository;
import com.library.repository.DashboardRepository;
import com.library.repository.FineRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.SettingsRepository;
import com.library.service.contracts.ReportExporter;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Thin compatibility façade delegating every call to the focused SRP services
 * assembled in {@link ApplicationContext}.
 * <p>
 * <b>After-SOLID Refactoring:</b> Contains no business logic, SQL, CSV formatting,
 * or conditional policy switching — it simply delegates to single-responsibility services.
 */
public class LibraryManagementService {

    private final BookService bookService;
    private final MemberService memberService;
    private final CirculationService circulationService;
    private final FineService fineService;
    private final ReportService reportService;
    private final ReportExporter reportExporter;
    private final NotificationService notificationService;

    public LibraryManagementService() {
        this(new ApplicationContext());
    }

    public LibraryManagementService(ApplicationContext ctx) {
        this.bookService = ctx.getBookService();
        this.memberService = ctx.getMemberService();
        this.circulationService = ctx.getCirculationService();
        this.fineService = ctx.getFineService();
        this.reportService = ctx.getReportService();
        this.reportExporter = ctx.getReportExporter();
        this.notificationService = ctx.getNotificationService();
    }

    public LibraryManagementService(BookRepository bookRepository,
                                    MemberRepository memberRepository,
                                    LoanRepository loanRepository,
                                    FineRepository fineRepository,
                                    SettingsRepository settingsRepository,
                                    DashboardRepository dashboardRepository,
                                    FineCalculator fineCalculator) {
        this.bookService = new BookService(bookRepository);
        this.memberService = new MemberService(memberRepository);
        this.circulationService = new CirculationService(
                bookRepository, memberRepository, loanRepository, settingsRepository, fineCalculator);
        this.fineService = new FineService(fineRepository, settingsRepository, fineCalculator);
        this.reportService = new ReportService(dashboardRepository);
        this.reportExporter = new CsvReportExporter();
        this.notificationService = new NotificationService(new OverdueReminderPrinter());
    }

    public DashboardStats loadDashboardStats() { return reportService.loadDashboardStats(); }
    public List<String[]> loadMemberActivityReport() { return reportService.loadMemberActivityReport(); }

    public List<PhysicalBook> searchBooks(String keyword, Integer categoryId) { return bookService.searchBooks(keyword, categoryId); }
    public List<Category> loadCategories() { return bookService.loadCategories(); }
    public List<Author> loadAuthors() { return bookService.loadAuthors(); }
    public String generateUniqueIsbn(String prefix) { return bookService.generateUniqueIsbn(prefix); }
    public int registerBook(PhysicalBook book, String authorName, String categoryName, int initialCopies) {
        return bookService.registerBook(book, authorName, categoryName, initialCopies);
    }
    public void updateBook(PhysicalBook book, String authorName, String categoryName) {
        bookService.updateBook(book, authorName, categoryName);
    }
    public void deleteBook(int bookId) { bookService.deleteBook(bookId); }
    public List<BookCopy> loadCopiesForBook(int bookId) { return bookService.loadCopiesForBook(bookId); }
    public List<BookCopy> loadAvailableCopies() { return bookService.loadAvailableCopies(); }
    public void addCopy(int bookId, String copyCode, String shelfLocation) { bookService.addCopy(bookId, copyCode, shelfLocation); }
    public void updateCopyStatus(int copyId, String status, String shelfLocation) { bookService.updateCopyStatus(copyId, status, shelfLocation); }
    public void deleteCopy(int copyId) { bookService.deleteCopy(copyId); }

    public List<Member> searchMembers(String keyword, String statusFilter) { return memberService.searchMembers(keyword, statusFilter); }
    public int registerMember(Member member) { return memberService.registerMember(member); }
    public void updateMember(Member member) { memberService.updateMember(member); }
    public void deactivateMember(int memberId) { memberService.deactivateMember(memberId); }
    public void deleteMember(int memberId) { memberService.deleteMember(memberId); }
    public List<Loan> loadMemberBorrowingHistory(int memberId) { return memberService.loadMemberBorrowingHistory(memberId); }

    public List<Loan> loadLoans(boolean activeOnly, boolean overdueOnly, String keyword) {
        return circulationService.loadLoans(activeOnly, overdueOnly, keyword);
    }
    public List<BookReturn> loadReturnHistory(String keyword) { return circulationService.loadReturnHistory(keyword); }
    public int issueLoan(int copyId, int memberId, Integer issuedByUserId, LocalDate borrowDate, LocalDate dueDate) {
        return circulationService.issueLoan(copyId, memberId, issuedByUserId, borrowDate, dueDate);
    }
    public BigDecimal returnLoan(Loan loan, Integer receivedByUserId, LocalDate returnDate, String conditionNotes) {
        return circulationService.returnLoan(loan, receivedByUserId, returnDate, conditionNotes);
    }

    public List<Fine> loadFines(String statusFilter, String keyword) { return fineService.loadFines(statusFilter, keyword); }
    public List<FinePayment> loadPaymentsForFine(int fineId) { return fineService.loadPaymentsForFine(fineId); }
    public void recordFinePayment(int fineId, BigDecimal amount, String method, Integer receivedByUserId, String notes) {
        fineService.recordFinePayment(fineId, amount, method, receivedByUserId, notes);
    }
    public BigDecimal previewCurrentFine(Loan loan, LocalDate asOfDate) { return fineService.previewCurrentFine(loan, asOfDate); }

    public void exportReportToCsv(Path outputPath, List<String> headers, List<String[]> rows) {
        reportExporter.export(outputPath, headers, rows);
    }
    public String sendOverdueNotification(Loan overdueLoan) { return notificationService.notifyOverdue(overdueLoan); }
}
