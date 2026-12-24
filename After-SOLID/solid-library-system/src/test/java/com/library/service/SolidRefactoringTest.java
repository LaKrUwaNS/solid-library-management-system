package com.library.service;

import com.library.model.Borrowable;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.PhysicalBook;
import com.library.model.ReferenceBook;
import com.library.service.contracts.OverdueNotifier;
import com.library.service.fine.FineCalculationStrategy;
import com.library.service.fine.FinePolicyRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SolidRefactoringTest {

    @Test
    void ocpAllowsRegisteringNewFineStrategyWithoutModifyingCalculator() {
        FinePolicyRegistry registry = FinePolicyRegistry.withDefaults();
        registry.register(new FineCalculationStrategy() {
            @Override
            public String getPolicyName() {
                return "HALF_RATE";
            }

            @Override
            public BigDecimal calculateFine(int overdueDays, BigDecimal dailyRate, int graceDays, BigDecimal maxFineCap) {
                return dailyRate.multiply(BigDecimal.valueOf(overdueDays))
                        .multiply(BigDecimal.valueOf(0.5))
                        .min(maxFineCap)
                        .setScale(2, RoundingMode.HALF_UP);
            }
        });

        FineCalculator calculator = new FineCalculator(registry);
        assertEquals(new BigDecimal("10.00"),
                calculator.calculateFine(10, "HALF_RATE", new BigDecimal("2.00"), 0, new BigDecimal("50.00")));
    }

    @Test
    void lspSeparatesBorrowableFromReferenceBook() {
        PhysicalBook book = new PhysicalBook(1, "978-0134494166", "Clean Architecture", 1, "Robert C. Martin",
                "Pearson", 1, "SE", 2017, false, 2, 1, null);
        ReferenceBook ref = new ReferenceBook(2, "978-0262046305", "CLRS", "Cormen", "MIT Press", "CS", 2022);

        assertInstanceOf(LibraryItem.class, book);
        assertInstanceOf(Borrowable.class, book);
        assertTrue(book.canBorrow());

        assertInstanceOf(LibraryItem.class, ref);
        assertFalse(ref instanceof Borrowable);
    }

    @Test
    void ispAndDipAllowInjectingFocusedOverdueNotifier() {
        OverdueNotifier mockNotifier = mock(OverdueNotifier.class);
        Loan loan = new Loan();
        loan.setMemberName("Amaya");
        when(mockNotifier.sendOverdueNotification(loan)).thenReturn("SENT");

        NotificationService notificationService = new NotificationService(mockNotifier);
        assertEquals("SENT", notificationService.notifyOverdue(loan));
        verify(mockNotifier).sendOverdueNotification(loan);
    }

    @Test
    void srpCsvReportExporterWritesEscapedCsv(@TempDir Path tempDir) throws Exception {
        CsvReportExporter exporter = new CsvReportExporter();
        Path out = tempDir.resolve("report.csv");
        exporter.export(out, List.of("Title", "Author"), List.<String[]>of(new String[]{"Clean \"Code\"", "Robert, Martin"}));

        List<String> lines = Files.readAllLines(out);
        assertEquals(2, lines.size());
        assertEquals("\"Title\",\"Author\"", lines.get(0));
        assertEquals("\"Clean \"\"Code\"\"\",\"Robert, Martin\"", lines.get(1));
    }
}
