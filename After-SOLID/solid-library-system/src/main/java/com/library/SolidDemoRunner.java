package com.library;

import com.library.model.Borrowable;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.PhysicalBook;
import com.library.model.ReferenceBook;
import com.library.service.FineCalculator;
import com.library.service.NotificationService;
import com.library.service.OverdueReminderPrinter;
import com.library.service.fine.FineCalculationStrategy;
import com.library.service.fine.FinePolicyRegistry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Console demonstration runner illustrating the 5 refactored SOLID principles
 * without launching the JavaFX GUI or requiring a live PostgreSQL connection.
 * Run with: {@code java -cp target/classes com.library.SolidDemoRunner}
 */
public class SolidDemoRunner {

    public static void main(String[] args) {
        System.out.println("=== ICT 431-2 After-SOLID Architecture Demonstration ===");

        // 1. SRP demonstration
        System.out.println("\n[SRP] Focused services: BookService, MemberService, CirculationService,");
        System.out.println("      FineService, ReportService, CsvReportExporter, NotificationService.");

        // 2. OCP demonstration — plug in a new Weekend-Discount strategy without editing FineCalculator
        FinePolicyRegistry registry = FinePolicyRegistry.withDefaults();
        registry.register(new FineCalculationStrategy() {
            @Override
            public String getPolicyName() {
                return "HALF_RATE_PROMO";
            }

            @Override
            public BigDecimal calculateFine(int overdueDays, BigDecimal dailyRate, int graceDays, BigDecimal maxFineCap) {
                BigDecimal raw = dailyRate.multiply(BigDecimal.valueOf(overdueDays)).multiply(BigDecimal.valueOf(0.5));
                return raw.min(maxFineCap).setScale(2, RoundingMode.HALF_UP);
            }
        });
        FineCalculator calculator = new FineCalculator(registry);
        System.out.println("\n[OCP] 10 days overdue @ $2.00:");
        System.out.println("      STANDARD       = $" + calculator.calculateFine(10, "STANDARD", BigDecimal.valueOf(2.00), 0, BigDecimal.valueOf(50.00)));
        System.out.println("      TIERED         = $" + calculator.calculateFine(10, "TIERED", BigDecimal.valueOf(2.00), 0, BigDecimal.valueOf(50.00)));
        System.out.println("      GRACE_PERIOD(2)= $" + calculator.calculateFine(10, "GRACE_PERIOD", BigDecimal.valueOf(2.00), 2, BigDecimal.valueOf(50.00)));
        System.out.println("      HALF_RATE_PROMO= $" + calculator.calculateFine(10, "HALF_RATE_PROMO", BigDecimal.valueOf(2.00), 0, BigDecimal.valueOf(50.00)));

        // 3. LSP demonstration — Borrowable capability separated from LibraryItem
        PhysicalBook lendable = new PhysicalBook(1, "978-0134494166", "Clean Architecture", 1, "Robert C. Martin",
                "Pearson", 1, "Software Engineering", 2017, false, 2, 1, null);
        ReferenceBook reference = new ReferenceBook(2, "978-0262046305", "CLRS Algorithms", "Thomas H. Cormen",
                "MIT Press", "Computer Science", 2022);
        LibraryItem[] catalog = {lendable, reference};
        System.out.println("\n[LSP] Iterating LibraryItem[] safely with Borrowable check:");
        for (LibraryItem item : catalog) {
            if (item instanceof Borrowable borrowable && borrowable.canBorrow()) {
                System.out.println("      " + item.getTitle() + " -> " + borrowable.borrow("MEM-2026-001"));
            } else {
                System.out.println("      " + item.getTitle() + " -> In-library reference only (no UnsupportedOperationException)");
            }
        }

        // 4. ISP demonstration — OverdueReminderPrinter implements only OverdueNotifier
        Loan overdueLoan = new Loan();
        overdueLoan.setMemberName("Amaya Perera");
        overdueLoan.setMemberCode("MEM-2026-001");
        overdueLoan.setCopyCode("CA-001");
        overdueLoan.setBookTitle("Clean Architecture");
        overdueLoan.setDueDate(LocalDate.now().minusDays(4));
        overdueLoan.setStatus("ACTIVE");
        NotificationService notificationService = new NotificationService(new OverdueReminderPrinter());
        System.out.println("\n[ISP] " + notificationService.notifyOverdue(overdueLoan));

        // 5. DIP demonstration
        System.out.println("\n[DIP] ApplicationContext injects ConnectionProvider, repositories,");
        System.out.println("      FinePolicyRegistry, ReportExporter, and OverdueNotifier via constructors.");
        System.out.println("\n=== Demonstration Complete ===");
    }
}
