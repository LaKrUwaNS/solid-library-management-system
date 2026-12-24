package com.library.repository;

import com.library.database.DatabaseConnectionManager;
import com.library.model.Fine;
import com.library.model.FinePayment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class FineRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(FineRepository.class);
    private final DatabaseConnectionManager connectionManager;

    public FineRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<Fine> findFines(String statusFilter, String keyword) {
        StringBuilder sql = new StringBuilder("""
                SELECT f.fine_id, f.loan_id, f.member_id, m.member_code, m.full_name AS member_name,
                       b.title AS book_title, f.overdue_days, f.amount, f.paid_amount,
                       f.status, f.assessed_date, f.policy_applied
                FROM fines f
                JOIN members m ON f.member_id = m.member_id
                JOIN loans l ON f.loan_id = l.loan_id
                JOIN book_copies bc ON l.copy_id = bc.copy_id
                JOIN books b ON bc.book_id = b.book_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            if ("OUTSTANDING".equalsIgnoreCase(statusFilter)) {
                sql.append(" AND f.status IN ('UNPAID', 'PARTIAL') ");
            } else {
                sql.append(" AND f.status = ? ");
                params.add(statusFilter.toUpperCase());
            }
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(m.full_name) LIKE ? OR LOWER(m.member_code) LIKE ? OR LOWER(b.title) LIKE ?) ");
            String p = "%" + keyword.trim().toLowerCase() + "%";
            params.add(p);
            params.add(p);
            params.add(p);
        }
        sql.append(" ORDER BY f.assessed_date DESC, f.fine_id DESC");

        List<Fine> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Fine f = new Fine();
                    f.setFineId(rs.getInt("fine_id"));
                    f.setLoanId(rs.getInt("loan_id"));
                    f.setMemberId(rs.getInt("member_id"));
                    f.setMemberCode(rs.getString("member_code"));
                    f.setMemberName(rs.getString("member_name"));
                    f.setBookTitle(rs.getString("book_title"));
                    f.setOverdueDays(rs.getInt("overdue_days"));
                    f.setAmount(rs.getBigDecimal("amount"));
                    f.setPaidAmount(rs.getBigDecimal("paid_amount"));
                    f.setStatus(rs.getString("status"));
                    f.setAssessedDate(rs.getDate("assessed_date").toLocalDate());
                    f.setPolicyApplied(rs.getString("policy_applied"));
                    list.add(f);
                }
            }
            return list;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load fines", ex);
            throw new DataAccessException("Failed to load fines.", ex);
        }
    }

    public void recordPaymentTransactional(int fineId, BigDecimal paymentAmount, String method,
                                           Integer receivedByUserId, String notes) {
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT amount, paid_amount, status FROM fines WHERE fine_id = ? FOR UPDATE";
                BigDecimal totalAmount;
                BigDecimal paidAmount;
                String status;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, fineId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Fine record not found.");
                        }
                        totalAmount = rs.getBigDecimal("amount");
                        paidAmount = rs.getBigDecimal("paid_amount");
                        status = rs.getString("status");
                    }
                }

                if ("PAID".equalsIgnoreCase(status) || "WAIVED".equalsIgnoreCase(status)) {
                    throw new IllegalStateException("Fine is already settled (" + status + ").");
                }

                BigDecimal remaining = totalAmount.subtract(paidAmount);
                if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0 || paymentAmount.compareTo(remaining) > 0) {
                    throw new IllegalArgumentException(
                            "Payment amount must be greater than 0 and at most remaining balance (" + remaining + ").");
                }

                String insertPaymentSql = """
                        INSERT INTO fine_payments (fine_id, received_by_user_id, amount, payment_method, notes)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insertPaymentSql)) {
                    ps.setInt(1, fineId);
                    if (receivedByUserId != null) {
                        ps.setInt(2, receivedByUserId);
                    } else {
                        ps.setNull(2, Types.INTEGER);
                    }
                    ps.setBigDecimal(3, paymentAmount);
                    ps.setString(4, method);
                    ps.setString(5, notes);
                    ps.executeUpdate();
                }

                BigDecimal newPaid = paidAmount.add(paymentAmount);
                String newStatus = newPaid.compareTo(totalAmount) >= 0 ? "PAID" : "PARTIAL";
                String updateFineSql = "UPDATE fines SET paid_amount = ?, status = ? WHERE fine_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateFineSql)) {
                    ps.setBigDecimal(1, newPaid);
                    ps.setString(2, newStatus);
                    ps.setInt(3, fineId);
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LOGGER.error("Failed to record fine payment for fineId={}", fineId, ex);
            throw new DataAccessException("Failed to record fine payment: " + ex.getMessage(), ex);
        }
    }

    public List<FinePayment> findPaymentsByFineId(int fineId) {
        String sql = """
                SELECT fp.payment_id, fp.fine_id, fp.received_by_user_id, u.username AS received_by_username,
                       fp.amount, fp.payment_method, fp.payment_date, fp.notes
                FROM fine_payments fp
                LEFT JOIN users u ON fp.received_by_user_id = u.user_id
                WHERE fp.fine_id = ?
                ORDER BY fp.payment_date DESC
                """;
        List<FinePayment> payments = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, fineId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FinePayment p = new FinePayment();
                    p.setPaymentId(rs.getInt("payment_id"));
                    p.setFineId(rs.getInt("fine_id"));
                    int uid = rs.getInt("received_by_user_id");
                    p.setReceivedByUserId(rs.wasNull() ? null : uid);
                    p.setReceivedByUsername(rs.getString("received_by_username"));
                    p.setAmount(rs.getBigDecimal("amount"));
                    p.setPaymentMethod(rs.getString("payment_method"));
                    Timestamp ts = rs.getTimestamp("payment_date");
                    p.setPaymentDate(ts != null ? ts.toLocalDateTime() : null);
                    p.setNotes(rs.getString("notes"));
                    payments.add(p);
                }
            }
            return payments;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load payment history for fineId={}", fineId, ex);
            throw new DataAccessException("Failed to load payment history.", ex);
        }
    }
}
