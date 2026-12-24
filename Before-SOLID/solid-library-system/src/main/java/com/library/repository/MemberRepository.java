package com.library.repository;

import com.library.database.DatabaseConnectionManager;
import com.library.model.Loan;
import com.library.model.Member;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MemberRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(MemberRepository.class);
    private final DatabaseConnectionManager connectionManager;

    public MemberRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<Member> searchMembers(String keyword, String statusFilter) {
        StringBuilder sql = new StringBuilder("""
                SELECT member_id, member_code, full_name, email, phone, address,
                       registration_date, membership_status
                FROM members
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(full_name) LIKE ? OR LOWER(member_code) LIKE ? OR LOWER(email) LIKE ?) ");
            String p = "%" + keyword.trim().toLowerCase() + "%";
            params.add(p);
            params.add(p);
            params.add(p);
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND membership_status = ? ");
            params.add(statusFilter.toUpperCase());
        }
        sql.append(" ORDER BY full_name ASC");

        List<Member> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapMember(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            LOGGER.error("Failed to search members", ex);
            throw new DataAccessException("Failed to load members from database.", ex);
        }
    }

    public Optional<Member> findById(int memberId) {
        String sql = """
                SELECT member_id, member_code, full_name, email, phone, address,
                       registration_date, membership_status
                FROM members WHERE member_id = ?
                """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapMember(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            LOGGER.error("Failed to load member id={}", memberId, ex);
            throw new DataAccessException("Failed to load member.", ex);
        }
    }

    public int createMember(Member member) {
        String sql = """
                INSERT INTO members (member_code, full_name, email, phone, address, registration_date, membership_status)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING member_id
                """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, member.getMemberCode().trim());
            ps.setString(2, member.getFullName().trim());
            ps.setString(3, member.getEmail().trim());
            ps.setString(4, member.getPhone().trim());
            ps.setString(5, member.getAddress().trim());
            LocalDate regDate = member.getRegistrationDate() != null ? member.getRegistrationDate() : LocalDate.now();
            ps.setDate(6, Date.valueOf(regDate));
            ps.setString(7, member.getMembershipStatus() != null ? member.getMembershipStatus() : "ACTIVE");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException ex) {
            LOGGER.error("Failed to register member '{}'", member.getFullName(), ex);
            throw new DataAccessException("Could not register member: " + ex.getMessage(), ex);
        }
    }

    public void updateMember(Member member) {
        String sql = """
                UPDATE members
                SET full_name = ?, email = ?, phone = ?, address = ?, membership_status = ?
                WHERE member_id = ?
                """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, member.getFullName().trim());
            ps.setString(2, member.getEmail().trim());
            ps.setString(3, member.getPhone().trim());
            ps.setString(4, member.getAddress().trim());
            ps.setString(5, member.getMembershipStatus());
            ps.setInt(6, member.getMemberId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to update member id={}", member.getMemberId(), ex);
            throw new DataAccessException("Could not update member: " + ex.getMessage(), ex);
        }
    }

    public void deactivateMember(int memberId) {
        String sql = "UPDATE members SET membership_status = 'INACTIVE' WHERE member_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to deactivate member id={}", memberId, ex);
            throw new DataAccessException("Could not deactivate member.", ex);
        }
    }

    public void deleteMember(int memberId) {
        String sql = "DELETE FROM members WHERE member_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to delete member id={}", memberId, ex);
            throw new DataAccessException(
                    "Cannot delete member with existing loans or fines. Use Deactivate instead.", ex);
        }
    }

    public List<Loan> findBorrowingHistory(int memberId) {
        String sql = """
                SELECT l.loan_id, l.copy_id, bc.copy_code, b.book_id, b.title AS book_title,
                       l.member_id, m.member_code, m.full_name AS member_name,
                       l.issued_by_user_id, u.username AS issued_by_username,
                       l.borrow_date, l.due_date, l.status
                FROM loans l
                JOIN book_copies bc ON l.copy_id = bc.copy_id
                JOIN books b ON bc.book_id = b.book_id
                JOIN members m ON l.member_id = m.member_id
                LEFT JOIN users u ON l.issued_by_user_id = u.user_id
                WHERE l.member_id = ?
                ORDER BY l.borrow_date DESC, l.loan_id DESC
                """;
        List<Loan> history = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(LoanRepository.mapLoan(rs));
                }
            }
            return history;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load borrowing history for memberId={}", memberId, ex);
            throw new DataAccessException("Failed to load member borrowing history.", ex);
        }
    }

    public String generateNextMemberCode() {
        String sql = "SELECT COALESCE(MAX(member_id), 0) + 1 FROM members";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            int next = rs.getInt(1);
            return String.format("MEM-%d-%03d", LocalDate.now().getYear(), next);
        } catch (SQLException ex) {
            LOGGER.error("Failed to generate member code", ex);
            throw new DataAccessException("Failed to generate member code.", ex);
        }
    }

    private Member mapMember(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setMemberId(rs.getInt("member_id"));
        m.setMemberCode(rs.getString("member_code"));
        m.setFullName(rs.getString("full_name"));
        m.setEmail(rs.getString("email"));
        m.setPhone(rs.getString("phone"));
        m.setAddress(rs.getString("address"));
        Date reg = rs.getDate("registration_date");
        m.setRegistrationDate(reg != null ? reg.toLocalDate() : null);
        m.setMembershipStatus(rs.getString("membership_status"));
        return m;
    }
}
