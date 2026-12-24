package com.library.service;

import com.library.database.ConnectionProvider;
import com.library.database.DatabaseConnectionManager;
import com.library.repository.BookRepository;
import com.library.repository.DashboardRepository;
import com.library.repository.FineRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.SettingsRepository;
import com.library.repository.UserRepository;
import com.library.service.contracts.OverdueNotifier;
import com.library.service.contracts.ReportExporter;
import com.library.service.fine.FinePolicyRegistry;

/**
 * DIP composition root assembling the After-SOLID application graph with constructor injection.
 */
public class ApplicationContext {

    private final ConnectionProvider connectionProvider;
    private final BookService bookService;
    private final MemberService memberService;
    private final CirculationService circulationService;
    private final FineService fineService;
    private final ReportService reportService;
    private final ReportExporter reportExporter;
    private final NotificationService notificationService;
    private final FineCalculator fineCalculator;
    private final AuthService authService;
    private final SettingsService settingsService;

    public ApplicationContext() {
        this(new DatabaseConnectionManager());
    }

    public ApplicationContext(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
        DatabaseConnectionManager jdbcManager = (connectionProvider instanceof DatabaseConnectionManager dcm)
                ? dcm
                : new DatabaseConnectionManager();

        BookRepository bookRepository = new BookRepository(jdbcManager);
        MemberRepository memberRepository = new MemberRepository(jdbcManager);
        LoanRepository loanRepository = new LoanRepository(jdbcManager);
        FineRepository fineRepository = new FineRepository(jdbcManager);
        SettingsRepository settingsRepository = new SettingsRepository(jdbcManager);
        DashboardRepository dashboardRepository = new DashboardRepository(jdbcManager);
        UserRepository userRepository = new UserRepository(jdbcManager);

        this.fineCalculator = new FineCalculator(FinePolicyRegistry.withDefaults());
        this.bookService = new BookService(bookRepository);
        this.memberService = new MemberService(memberRepository);
        this.circulationService = new CirculationService(
                bookRepository, memberRepository, loanRepository, settingsRepository, fineCalculator);
        this.fineService = new FineService(fineRepository, settingsRepository, fineCalculator);
        this.reportService = new ReportService(dashboardRepository);
        this.reportExporter = new CsvReportExporter();
        OverdueNotifier notifier = new OverdueReminderPrinter();
        this.notificationService = new NotificationService(notifier);
        this.authService = new AuthService(userRepository);
        this.settingsService = new SettingsService(settingsRepository);
    }

    public ConnectionProvider getConnectionProvider() { return connectionProvider; }
    public BookService getBookService() { return bookService; }
    public MemberService getMemberService() { return memberService; }
    public CirculationService getCirculationService() { return circulationService; }
    public FineService getFineService() { return fineService; }
    public ReportService getReportService() { return reportService; }
    public ReportExporter getReportExporter() { return reportExporter; }
    public NotificationService getNotificationService() { return notificationService; }
    public FineCalculator getFineCalculator() { return fineCalculator; }
    public AuthService getAuthService() { return authService; }
    public SettingsService getSettingsService() { return settingsService; }
}
