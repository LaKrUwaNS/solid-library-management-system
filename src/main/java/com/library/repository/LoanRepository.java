package com.library.repository;

import com.library.database.DatabaseConnectionManager;
import com.library.model.BookReturn;
import com.library.model.Loan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoanRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoanRepository.class);
    private final DatabaseConnectionManager connectionManager;

    public LoanRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<Loan> findLoans(boolean activeOnly, boolean overdueOnly, String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT l.loan_id, l.copy_id, bc.copy_code, b.book_id, b.title AS book_title,
                       l.member_id, m.member_code, m.full_name AS member_name,
                       l.issued_by_user_id, u.username AS issued_by_username,
                       l.borrow_date, l.due_date, l.status
                FROM loans l
                JOIN book_copies bc ON l.copy_id = bc.copy_id
                JOIN books b ON bc.book_id = b.book_id
                JOIN members m ON l.member_id = m.member_id
                LEFT JOIN users u ON l.issued_by_user_id = u.user_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (activeOnly) {
            sql.append(" AND l.status IN ('ACTIVE', 'OVERDUE') ");
        }
        if (overdueOnly) {
            sql.append(" AND l.status IN ('ACTIVE', 'OVERDUE') AND l.due_date < CURRENT_DATE ");
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE ? OR LOWER(bc.copy_code) LIKE ? OR LOWER(m.full_name) LIKE ? OR LOWER(m.member_code) LIKE ?) ");
            String p = "%" + keyword.trim().toLowerCase() + "%";
            params.add(p);
            params.add(p);
            params.add(p);
            params.add(p);
        }
        sql.append(" ORDER BY l.borrow_date DESC, l.loan_id DESC");

        List<Loan> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLoan(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            LOGGER.error("Failed to query loans", ex);
            throw new DataAccessException("Failed to load loans.", ex);
        }
    }

    public int countActiveLoansByMember(int memberId) {
        String sql = "SELECT COUNT(*) FROM loans WHERE member_id = ? AND status IN ('ACTIVE', 'OVERDUE')";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException ex) {
            LOGGER.error("Failed to count active loans for memberId={}", memberId, ex);
            throw new DataAccessException("Failed to check member active loan count.", ex);
        }
    }

    public int issueLoanTransactional(int copyId, int memberId, Integer issuedByUserId,
                                      LocalDate borrowDate, LocalDate dueDate) {
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Lock copy row to prevent concurrent double-issuing
                String lockCopySql = """
                        SELECT bc.status, b.is_reference_only
                        FROM book_copies bc
                        JOIN books b ON bc.book_id = b.book_id
                        WHERE bc.copy_id = ?
                        FOR UPDATE
                        """;
                try (PreparedStatement ps = conn.prepareStatement(lockCopySql)) {
                    ps.setInt(1, copyId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Selected book copy does not exist.");
                        }
                        if (rs.getBoolean("is_reference_only")) {
                            throw new IllegalStateException("Reference-only books cannot be borrowed.");
                        }
                        String copyStatus = rs.getString("status");
                        if (!"AVAILABLE".equalsIgnoreCase(copyStatus)) {
                            throw new IllegalStateException("Copy is not available (current status: " + copyStatus + ").");
                        }
                    }
                }

                String memberCheckSql = "SELECT membership_status FROM members WHERE member_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(memberCheckSql)) {
                    ps.setInt(1, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Selected member does not exist.");
                        }
                        if (!"ACTIVE".equalsIgnoreCase(rs.getString("membership_status"))) {
                            throw new IllegalStateException("Only ACTIVE members can borrow books.");
                        }
                    }
                }

                String insertLoanSql = """
                        INSERT INTO loans (copy_id, member_id, issued_by_user_id, borrow_date, due_date, status)
                        VALUES (?, ?, ?, ?, ?, 'ACTIVE')
                        RETURNING loan_id
                        """;
                int loanId;
                try (PreparedStatement ps = conn.prepareStatement(insertLoanSql)) {
                    ps.setInt(1, copyId);
                    ps.setInt(2, memberId);
                    if (issuedByUserId != null) {
                        ps.setInt(3, issuedByUserId);
                    } else {
                        ps.setNull(3, Types.INTEGER);
                    }
                    ps.setDate(4, Date.valueOf(borrowDate));
                    ps.setDate(5, Date.valueOf(dueDate));
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        loanId = rs.getInt(1);
                    }
                }

                String updateCopySql = "UPDATE book_copies SET status = 'BORROWED' WHERE copy_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateCopySql)) {
                    ps.setInt(1, copyId);
                    ps.executeUpdate();
                }

                conn.commit();
                return loanId;
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LOGGER.error("Transaction failed while issuing loan", ex);
            throw new DataAccessException("Failed to issue loan: " + ex.getMessage(), ex);
        }
    }

    public void returnLoanTransactional(int loanId, Integer receivedByUserId, LocalDate returnDate,
                                        int overdueDays, BigDecimal fineAmount, String policyApplied,
                                        String conditionNotes) {
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockLoanSql = """
                        SELECT copy_id, member_id, borrow_date, status
                        FROM loans
                        WHERE loan_id = ?
                        FOR UPDATE
                        """;
                int copyId;
                int memberId;
                LocalDate borrowDate;
                try (PreparedStatement ps = conn.prepareStatement(lockLoanSql)) {
                    ps.setInt(1, loanId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Loan record not found.");
                        }
                        if ("RETURNED".equalsIgnoreCase(rs.getString("status"))) {
                            throw new IllegalStateException("This loan has already been returned.");
                        }
                        copyId = rs.getInt("copy_id");
                        memberId = rs.getInt("member_id");
                        borrowDate = rs.getDate("borrow_date").toLocalDate();
                    }
                }

                if (returnDate.isBefore(borrowDate)) {
                    throw new IllegalArgumentException("Return date cannot be earlier than borrow date.");
                }

                String insertReturnSql = """
                        INSERT INTO returns (loan_id, received_by_user_id, return_date, overdue_days, condition_notes)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insertReturnSql)) {
                    ps.setInt(1, loanId);
                    if (receivedByUserId != null) {
                        ps.setInt(2, receivedByUserId);
                    } else {
                        ps.setNull(2, Types.INTEGER);
                    }
                    ps.setDate(3, Date.valueOf(returnDate));
                    ps.setInt(4, overdueDays);
                    ps.setString(5, conditionNotes);
                    ps.executeUpdate();
                }

                String updateLoanSql = "UPDATE loans SET status = 'RETURNED' WHERE loan_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateLoanSql)) {
                    ps.setInt(1, loanId);
                    ps.executeUpdate();
                }

                String updateCopySql = "UPDATE book_copies SET status = 'AVAILABLE' WHERE copy_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateCopySql)) {
                    ps.setInt(1, copyId);
                    ps.executeUpdate();
                }

                if (overdueDays > 0 && fineAmount != null && fineAmount.compareTo(BigDecimal.ZERO) > 0) {
                    String insertFineSql = """
                            INSERT INTO fines (loan_id, member_id, overdue_days, amount, paid_amount, status, assessed_date, policy_applied)
                            VALUES (?, ?, ?, ?, 0.00, 'UNPAID', ?, ?)
                            """;
                    try (PreparedStatement ps = conn.prepareStatement(insertFineSql)) {
                        ps.setInt(1, loanId);
                        ps.setInt(2, memberId);
                        ps.setInt(3, overdueDays);
                        ps.setBigDecimal(4, fineAmount);
                        ps.setDate(5, Date.valueOf(returnDate));
                        ps.setString(6, policyApplied);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LOGGER.error("Transaction failed while returning loanId={}", loanId, ex);
            throw new DataAccessException("Failed to record book return: " + ex.getMessage(), ex);
        }
    }

    public List<BookReturn> findReturnHistory(String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT r.return_id, r.loan_id, bc.copy_code, b.title AS book_title,
                       m.member_code, m.full_name AS member_name,
                       r.received_by_user_id, u.username AS received_by_username,
                       l.borrow_date, l.due_date, r.return_date, r.overdue_days, r.condition_notes
                FROM returns r
                JOIN loans l ON r.loan_id = l.loan_id
                JOIN book_copies bc ON l.copy_id = bc.copy_id
                JOIN books b ON bc.book_id = b.book_id
                JOIN members m ON l.member_id = m.member_id
                LEFT JOIN users u ON r.received_by_user_id = u.user_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE ? OR LOWER(bc.copy_code) LIKE ? OR LOWER(m.full_name) LIKE ?) ");
            String p = "%" + keyword.trim().toLowerCase() + "%";
            params.add(p);
            params.add(p);
            params.add(p);
        }
        sql.append(" ORDER BY r.return_date DESC, r.return_id DESC");

        List<BookReturn> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BookReturn br = new BookReturn();
                    br.setReturnId(rs.getInt("return_id"));
                    br.setLoanId(rs.getInt("loan_id"));
                    br.setCopyCode(rs.getString("copy_code"));
                    br.setBookTitle(rs.getString("book_title"));
                    br.setMemberCode(rs.getString("member_code"));
                    br.setMemberName(rs.getString("member_name"));
                    int uid = rs.getInt("received_by_user_id");
                    br.setReceivedByUserId(rs.wasNull() ? null : uid);
                    br.setReceivedByUsername(rs.getString("received_by_username"));
                    br.setBorrowDate(rs.getDate("borrow_date").toLocalDate());
                    br.setDueDate(rs.getDate("due_date").toLocalDate());
                    br.setReturnDate(rs.getDate("return_date").toLocalDate());
                    br.setOverdueDays(rs.getInt("overdue_days"));
                    br.setConditionNotes(rs.getString("condition_notes"));
                    list.add(br);
                }
            }
            return list;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load return history", ex);
            throw new DataAccessException("Failed to load return history.", ex);
        }
    }

    static Loan mapLoan(ResultSet rs) throws SQLException {
        Loan loan = new Loan();
        loan.setLoanId(rs.getInt("loan_id"));
        loan.setCopyId(rs.getInt("copy_id"));
        loan.setCopyCode(rs.getString("copy_code"));
        loan.setBookId(rs.getInt("book_id"));
        loan.setBookTitle(rs.getString("book_title"));
        loan.setMemberId(rs.getInt("member_id"));
        loan.setMemberCode(rs.getString("member_code"));
        loan.setMemberName(rs.getString("member_name"));
        int uid = rs.getInt("issued_by_user_id");
        loan.setIssuedByUserId(rs.wasNull() ? null : uid);
        loan.setIssuedByUsername(rs.getString("issued_by_username"));
        loan.setBorrowDate(rs.getDate("borrow_date").toLocalDate());
        loan.setDueDate(rs.getDate("due_date").toLocalDate());
        loan.setStatus(rs.getString("status"));
        return loan;
    }
}
