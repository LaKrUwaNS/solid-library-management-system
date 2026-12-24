package com.library.repository;

import com.library.database.DatabaseConnectionManager;
import com.library.model.Author;
import com.library.model.BookCopy;
import com.library.model.Category;
import com.library.model.PhysicalBook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(BookRepository.class);
    private final DatabaseConnectionManager connectionManager;

    public BookRepository(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public List<PhysicalBook> searchBooks(String keyword, Integer categoryId) {
        StringBuilder sql = new StringBuilder("""
                SELECT b.book_id, b.isbn, b.title, b.author_id, a.full_name AS author_name,
                       b.publisher, b.category_id, c.category_name, b.publication_year,
                       b.is_reference_only, b.created_at,
                       COUNT(bc.copy_id) AS total_copies,
                       COUNT(bc.copy_id) FILTER (WHERE bc.status = 'AVAILABLE') AS available_copies
                FROM books b
                JOIN authors a ON b.author_id = a.author_id
                JOIN categories c ON b.category_id = c.category_id
                LEFT JOIN book_copies bc ON b.book_id = bc.book_id
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(b.title) LIKE ? OR LOWER(b.isbn) LIKE ? OR LOWER(a.full_name) LIKE ?) ");
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (categoryId != null && categoryId > 0) {
            sql.append(" AND b.category_id = ? ");
            params.add(categoryId);
        }
        sql.append("""
                GROUP BY b.book_id, a.full_name, c.category_name
                ORDER BY b.title ASC
                """);

        List<PhysicalBook> books = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(mapBook(rs));
                }
            }
            return books;
        } catch (SQLException ex) {
            LOGGER.error("Failed to search books", ex);
            throw new DataAccessException("Failed to load books from database.", ex);
        }
    }

    public Optional<PhysicalBook> findById(int bookId) {
        String sql = """
                SELECT b.book_id, b.isbn, b.title, b.author_id, a.full_name AS author_name,
                       b.publisher, b.category_id, c.category_name, b.publication_year,
                       b.is_reference_only, b.created_at,
                       COUNT(bc.copy_id) AS total_copies,
                       COUNT(bc.copy_id) FILTER (WHERE bc.status = 'AVAILABLE') AS available_copies
                FROM books b
                JOIN authors a ON b.author_id = a.author_id
                JOIN categories c ON b.category_id = c.category_id
                LEFT JOIN book_copies bc ON b.book_id = bc.book_id
                WHERE b.book_id = ?
                GROUP BY b.book_id, a.full_name, c.category_name
                """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapBook(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            LOGGER.error("Failed to find book id={}", bookId, ex);
            throw new DataAccessException("Failed to load book details.", ex);
        }
    }

    public List<Category> findAllCategories() {
        String sql = "SELECT category_id, category_name, description FROM categories ORDER BY category_name";
        List<Category> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getString("description")
                ));
            }
            return list;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load categories", ex);
            throw new DataAccessException("Failed to load categories.", ex);
        }
    }

    public List<Author> findAllAuthors() {
        String sql = "SELECT author_id, full_name, biography FROM authors ORDER BY full_name";
        List<Author> list = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Author(
                        rs.getInt("author_id"),
                        rs.getString("full_name"),
                        rs.getString("biography")
                ));
            }
            return list;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load authors", ex);
            throw new DataAccessException("Failed to load authors.", ex);
        }
    }

    public boolean existsByIsbn(String isbn, Integer excludeBookId) {
        String normalized = com.library.util.IsbnUtil.normalize(isbn);
        String sql = excludeBookId != null && excludeBookId > 0
                ? "SELECT 1 FROM books WHERE REPLACE(REPLACE(isbn, '-', ''), ' ', '') = ? AND book_id <> ?"
                : "SELECT 1 FROM books WHERE REPLACE(REPLACE(isbn, '-', ''), ' ', '') = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            if (excludeBookId != null && excludeBookId > 0) {
                ps.setInt(2, excludeBookId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            LOGGER.error("Failed to check duplicate ISBN '{}'", isbn, ex);
            throw new DataAccessException("Failed to verify ISBN uniqueness.", ex);
        }
    }

    public int createBookWithInitialCopies(PhysicalBook book, String authorName, String categoryName, int initialCopies) {
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int authorId = getOrCreateAuthor(conn, authorName);
                int categoryId = getOrCreateCategory(conn, categoryName);

                String insertBookSql = """
                        INSERT INTO books (isbn, title, author_id, publisher, category_id, publication_year, is_reference_only)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        RETURNING book_id
                        """;
                int bookId;
                try (PreparedStatement ps = conn.prepareStatement(insertBookSql)) {
                    ps.setString(1, book.getIsbn().trim());
                    ps.setString(2, book.getTitle().trim());
                    ps.setInt(3, authorId);
                    ps.setString(4, book.getPublisher().trim());
                    ps.setInt(5, categoryId);
                    ps.setInt(6, book.getPublicationYear());
                    ps.setBoolean(7, book.isReferenceOnly());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        bookId = rs.getInt(1);
                    }
                }

                String insertCopySql = """
                        INSERT INTO book_copies (book_id, copy_code, status, shelf_location, acquired_date)
                        VALUES (?, ?, 'AVAILABLE', ?, ?)
                        """;
                String prefix = "BK-" + String.format("%04d", bookId);
                try (PreparedStatement ps = conn.prepareStatement(insertCopySql)) {
                    for (int i = 1; i <= initialCopies; i++) {
                        ps.setInt(1, bookId);
                        ps.setString(2, prefix + "-C" + i);
                        ps.setString(3, "MAIN-STACK");
                        ps.setDate(4, Date.valueOf(LocalDate.now()));
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                conn.commit();
                return bookId;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LOGGER.error("Failed to create book '{}'", book.getTitle(), ex);
            throw new DataAccessException("Could not save book: " + ex.getMessage(), ex);
        }
    }

    public void updateBook(PhysicalBook book, String authorName, String categoryName) {
        try (Connection conn = connectionManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int authorId = getOrCreateAuthor(conn, authorName);
                int categoryId = getOrCreateCategory(conn, categoryName);
                String sql = """
                        UPDATE books
                        SET isbn = ?, title = ?, author_id = ?, publisher = ?,
                            category_id = ?, publication_year = ?, is_reference_only = ?
                        WHERE book_id = ?
                        """;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, book.getIsbn().trim());
                    ps.setString(2, book.getTitle().trim());
                    ps.setInt(3, authorId);
                    ps.setString(4, book.getPublisher().trim());
                    ps.setInt(5, categoryId);
                    ps.setInt(6, book.getPublicationYear());
                    ps.setBoolean(7, book.isReferenceOnly());
                    ps.setInt(8, book.getBookId());
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LOGGER.error("Failed to update book id={}", book.getBookId(), ex);
            throw new DataAccessException("Could not update book: " + ex.getMessage(), ex);
        }
    }

    public void deleteBook(int bookId) {
        String sql = "DELETE FROM books WHERE book_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to delete book id={}", bookId, ex);
            throw new DataAccessException(
                    "Cannot delete book while copies have existing loan records.", ex);
        }
    }

    public List<BookCopy> findCopiesByBookId(int bookId) {
        String sql = """
                SELECT bc.copy_id, bc.book_id, b.title, b.isbn, bc.copy_code,
                       bc.status, bc.shelf_location, bc.acquired_date, b.is_reference_only
                FROM book_copies bc
                JOIN books b ON bc.book_id = b.book_id
                WHERE bc.book_id = ?
                ORDER BY bc.copy_code
                """;
        List<BookCopy> copies = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    copies.add(mapCopy(rs));
                }
            }
            return copies;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load copies for bookId={}", bookId, ex);
            throw new DataAccessException("Failed to load book copies.", ex);
        }
    }

    public List<BookCopy> findAvailableCopiesForBorrowing() {
        String sql = """
                SELECT bc.copy_id, bc.book_id, b.title, b.isbn, bc.copy_code,
                       bc.status, bc.shelf_location, bc.acquired_date, b.is_reference_only
                FROM book_copies bc
                JOIN books b ON bc.book_id = b.book_id
                WHERE bc.status = 'AVAILABLE'
                ORDER BY b.title, bc.copy_code
                """;
        List<BookCopy> copies = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                copies.add(mapCopy(rs));
            }
            return copies;
        } catch (SQLException ex) {
            LOGGER.error("Failed to load available copies", ex);
            throw new DataAccessException("Failed to load available copies.", ex);
        }
    }

    public void addCopy(int bookId, String copyCode, String shelfLocation) {
        String sql = """
                INSERT INTO book_copies (book_id, copy_code, status, shelf_location, acquired_date)
                VALUES (?, ?, 'AVAILABLE', ?, ?)
                """;
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            ps.setString(2, copyCode.trim());
            ps.setString(3, shelfLocation != null ? shelfLocation.trim() : "MAIN-STACK");
            ps.setDate(4, Date.valueOf(LocalDate.now()));
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to add copy '{}' for bookId={}", copyCode, bookId, ex);
            throw new DataAccessException("Could not add book copy: " + ex.getMessage(), ex);
        }
    }

    public void updateCopyStatus(int copyId, String newStatus, String shelfLocation) {
        String sql = "UPDATE book_copies SET status = ?, shelf_location = ? WHERE copy_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setString(2, shelfLocation);
            ps.setInt(3, copyId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to update copyId={}", copyId, ex);
            throw new DataAccessException("Could not update copy status.", ex);
        }
    }

    public void deleteCopy(int copyId) {
        String sql = "DELETE FROM book_copies WHERE copy_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, copyId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.error("Failed to delete copyId={}", copyId, ex);
            throw new DataAccessException("Cannot delete copy with existing loan history.", ex);
        }
    }

    private int getOrCreateAuthor(Connection conn, String authorName) throws SQLException {
        String clean = authorName.trim();
        String findSql = "SELECT author_id FROM authors WHERE LOWER(full_name) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setString(1, clean);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        String insertSql = "INSERT INTO authors (full_name) VALUES (?) RETURNING author_id";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setString(1, clean);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private int getOrCreateCategory(Connection conn, String categoryName) throws SQLException {
        String clean = categoryName.trim();
        String findSql = "SELECT category_id FROM categories WHERE LOWER(category_name) = LOWER(?)";
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setString(1, clean);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        String insertSql = "INSERT INTO categories (category_name) VALUES (?) RETURNING category_id";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setString(1, clean);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private PhysicalBook mapBook(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new PhysicalBook(
                rs.getInt("book_id"),
                rs.getString("isbn"),
                rs.getString("title"),
                rs.getInt("author_id"),
                rs.getString("author_name"),
                rs.getString("publisher"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getInt("publication_year"),
                rs.getBoolean("is_reference_only"),
                rs.getInt("total_copies"),
                rs.getInt("available_copies"),
                ts != null ? ts.toLocalDateTime() : null
        );
    }

    private BookCopy mapCopy(ResultSet rs) throws SQLException {
        BookCopy copy = new BookCopy();
        copy.setCopyId(rs.getInt("copy_id"));
        copy.setBookId(rs.getInt("book_id"));
        copy.setBookTitle(rs.getString("title"));
        copy.setIsbn(rs.getString("isbn"));
        copy.setCopyCode(rs.getString("copy_code"));
        copy.setStatus(rs.getString("status"));
        copy.setShelfLocation(rs.getString("shelf_location"));
        Date acquired = rs.getDate("acquired_date");
        copy.setAcquiredDate(acquired != null ? acquired.toLocalDate() : null);
        copy.setReferenceOnly(rs.getBoolean("is_reference_only"));
        return copy;
    }
}
