package com.library.service;

import com.library.model.BookCopy;
import com.library.model.Member;
import com.library.model.PhysicalBook;
import com.library.repository.BookRepository;
import com.library.repository.DashboardRepository;
import com.library.repository.FineRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.SettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryManagementServiceTest {

    @Mock private BookRepository bookRepository;
    @Mock private MemberRepository memberRepository;
    @Mock private LoanRepository loanRepository;
    @Mock private FineRepository fineRepository;
    @Mock private SettingsRepository settingsRepository;
    @Mock private DashboardRepository dashboardRepository;

    private LibraryManagementService service;

    @BeforeEach
    void setUp() {
        service = new LibraryManagementService(
                bookRepository, memberRepository, loanRepository,
                fineRepository, settingsRepository, dashboardRepository,
                new FineCalculator()
        );
    }

    @Test
    void rejectsDuplicateIsbnOnBookRegistration() {
        PhysicalBook book = new PhysicalBook();
        book.setIsbn("978-0134494166");
        book.setTitle("Clean Architecture");
        book.setPublisher("Pearson");
        book.setPublicationYear(2017);

        when(bookRepository.existsByIsbn("978-0134494166", null)).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.registerBook(book, "Robert C. Martin", "Software Engineering", 2));
        assertTrue(ex.getMessage().toLowerCase().contains("already exists"));
        verify(bookRepository, never()).createBookWithInitialCopies(any(), any(), any(), anyInt());
    }

    @Test
    void blocksInactiveMemberFromBorrowing() {
        Member inactive = new Member();
        inactive.setMemberId(10);
        inactive.setFullName("Inactive User");
        inactive.setMembershipStatus("INACTIVE");
        when(memberRepository.findById(10)).thenReturn(Optional.of(inactive));

        assertThrows(IllegalStateException.class,
                () -> service.issueLoan(1, 10, 1, LocalDate.now(), LocalDate.now().plusDays(14)));
        verify(loanRepository, never()).issueLoanTransactional(anyInt(), anyInt(), any(), any(), any());
    }

    @Test
    void enforcesMaxActiveLoansLimit() {
        Member active = new Member();
        active.setMemberId(5);
        active.setMemberCode("MEM-2026-005");
        active.setMembershipStatus("ACTIVE");
        when(memberRepository.findById(5)).thenReturn(Optional.of(active));
        when(settingsRepository.loadAllSettings()).thenReturn(Map.of("borrowing.max_active_loans_per_member", "2"));
        when(loanRepository.countActiveLoansByMember(5)).thenReturn(2);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.issueLoan(1, 5, 1, LocalDate.now(), LocalDate.now().plusDays(14)));
        assertTrue(ex.getMessage().contains("maximum active loan limit"));
    }

    @Test
    void referenceBookBlockedGracefullyByBorrowableCapabilityCheck() {
        Member active = new Member();
        active.setMemberId(7);
        active.setMemberCode("MEM-2026-007");
        active.setMembershipStatus("ACTIVE");
        when(memberRepository.findById(7)).thenReturn(Optional.of(active));
        when(settingsRepository.loadAllSettings()).thenReturn(Map.of("borrowing.max_active_loans_per_member", "5"));
        when(loanRepository.countActiveLoansByMember(7)).thenReturn(0);

        BookCopy refCopy = new BookCopy();
        refCopy.setCopyId(99);
        refCopy.setBookId(42);
        when(bookRepository.findAvailableCopiesForBorrowing()).thenReturn(List.of(refCopy));

        PhysicalBook refBook = new PhysicalBook();
        refBook.setBookId(42);
        refBook.setTitle("Reference Encyclopedia");
        refBook.setReferenceOnly(true);
        when(bookRepository.findById(42)).thenReturn(Optional.of(refBook));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.issueLoan(99, 7, 1, LocalDate.now(), LocalDate.now().plusDays(14)));
        assertTrue(ex.getMessage().contains("Reference-only"));
    }
}
