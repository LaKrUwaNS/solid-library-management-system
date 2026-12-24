package com.library.repository;

import com.library.database.DatabaseConnectionManager;
import com.library.model.DashboardStats;
import com.library.model.Loan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(DashboardRepository.class);
    private final DatabaseConnectionManager connectionManager;

    public DashboardRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public DashboardStats loadDashboardStats() {
        DashboardStats stats = new DashboardStats();
        try (Connection conn = connectionManager.getConnection()) {
            String summarySql = """
                    SELECT
                        (SELECT COUNT(*) FROM books) AS total_books,
                        (SELECT COUNT(*) FROM book_copies) AS total_copies,
                        (SELECT COUNT(*) FROM book_copies WHERE status = 'AVAILABLE') AS available_copies,
                        (SELECT COUNT(*) FROM book_copies WHERE status = 'BORROWED') AS borrowed_copies,
                        (SELECT COUNT(*) FROM members WHERE membership_status = 'ACTIVE') AS active_members,
                        (SELECT COUNT(*) FROM loans WHERE status IN ('ACTIVE', 'OVERDUE') AND due_date < CURRENT_DATE) AS overdue_loans,
                        (SELECT COALESCE(SUM(amount - paid_amount), 0.00) FROM fines WHERE status IN ('UNPAID', 'PARTIAL')) AS outstanding_fines
                    """;
            try (PreparedStatement ps = conn.prepareStatement(summarySql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalBooks(rs.getInt("total_books"));
                    stats.setTotalCopies(rs.getInt("total_copies"));
                    stats.setAvailableCopies(rs.getInt("available_copies"));
                    stats.setBorrowedCopies(rs.getInt("borrowed_copies"));
                    stats.setRegisteredMembers(rs.getInt("active_members"));
                    stats.setOverdueLoans(rs.getInt("overdue_loans"));
                    BigDecimal fines = rs.getBigDecimal("outstanding_fines");
                    stats.setOutstandingFinesTotal(fines != null ? fines : BigDecimal.ZERO);
                }
            }

            String categorySql = """
                    SELECT c.category_name, COUNT(b.book_id) AS book_count
                    FROM categories c
                    LEFT JOIN books b ON c.category_id = b.category_id
                    GROUP BY c.category_name
                    HAVING COUNT(b.book_id) > 0
                    ORDER BY book_count DESC, c.category_name
                    """;
            Map<String, Integer> categoryMap = new LinkedHashMap<>();
            try (PreparedStatement ps = conn.prepareStatement(categorySql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    categoryMap.put(rs.getString("category_name"), rs.getInt("book_count"));
                }
            }
            stats.setBooksByCategory(categoryMap);

            String recentSql = """
                    SELECT l.loan_id, l.copy_id, bc.copy_code, b.book_id, b.title AS book_title,
                           l.member_id, m.member_code, m.full_name AS member_name,
                           l.issued_by_user_id, u.username AS issued_by_username,
                           l.borrow_date, l.due_date, l.status
                    FROM loans l
                    JOIN book_copies bc ON l.copy_id = bc.copy_id
                    JOIN books b ON bc.book_id = b.book_id
                    JOIN members m ON l.member_id = m.member_id
                    LEFT JOIN users u ON l.issued_by_user_id = u.user_id
                    ORDER BY l.borrow_date DESC, l.loan_id DESC
                    LIMIT 10
                    """;
            List<Loan> recent = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(recentSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    recent.add(LoanRepository.mapLoan(rs));
                }
            }
            stats.setRecentLoans(recent);
            return stats;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load dashboard statistics", ex);
            throw new DataAccessException("Failed to load dashboard statistics from PostgreSQL.", ex);
        }
    }

    public List<String[]> loadMemberActivityReport() {
        String sql = """
                SELECT m.member_code, m.full_name, m.membership_status,
                       COUNT(l.loan_id) AS total_loans,
                       COUNT(l.loan_id) FILTER (WHERE l.status IN ('ACTIVE', 'OVERDUE')) AS active_loans,
                       COALESCE(SUM(f.amount - f.paid_amount) FILTER (WHERE f.status IN ('UNPAID', 'PARTIAL')), 0.00) AS unpaid_fines
                FROM members m
                LEFT JOIN loans l ON m.member_id = l.member_id
                LEFT JOIN fines f ON l.loan_id = f.loan_id
                GROUP BY m.member_id, m.member_code, m.full_name, m.membership_status
                ORDER BY total_loans DESC, m.full_name
                """;
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                        rs.getString("member_code"),
                        rs.getString("full_name"),
                        rs.getString("membership_status"),
                        String.valueOf(rs.getInt("total_loans")),
                        String.valueOf(rs.getInt("active_loans")),
                        rs.getBigDecimal("unpaid_fines").toPlainString()
                });
            }
            return rows;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load member activity report", ex);
            throw new DataAccessException("Failed to generate member activity report.", ex);
        }
    }
}
