-- =============================================================================
-- SOLID Principles Library Management System (ICT 431-2)
-- PostgreSQL 16 Normalized Database Schema
-- =============================================================================

CREATE TABLE IF NOT EXISTS roles (
    role_id     SERIAL PRIMARY KEY,
    role_name   VARCHAR(30) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS users (
    user_id       SERIAL PRIMARY KEY,
    username      VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role_id       INT NOT NULL REFERENCES roles(role_id) ON DELETE RESTRICT,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS categories (
    category_id   SERIAL PRIMARY KEY,
    category_name VARCHAR(80) NOT NULL UNIQUE,
    description   VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS authors (
    author_id SERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL UNIQUE,
    biography TEXT
);

CREATE TABLE IF NOT EXISTS books (
    book_id           SERIAL PRIMARY KEY,
    isbn              VARCHAR(20) NOT NULL UNIQUE,
    title             VARCHAR(200) NOT NULL,
    author_id         INT NOT NULL REFERENCES authors(author_id) ON DELETE RESTRICT,
    publisher         VARCHAR(120) NOT NULL,
    category_id       INT NOT NULL REFERENCES categories(category_id) ON DELETE RESTRICT,
    publication_year  INT NOT NULL CHECK (publication_year BETWEEN 1450 AND 2100),
    is_reference_only BOOLEAN NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS book_copies (
    copy_id        SERIAL PRIMARY KEY,
    book_id        INT NOT NULL REFERENCES books(book_id) ON DELETE CASCADE,
    copy_code      VARCHAR(40) NOT NULL UNIQUE,
    status         VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
                   CHECK (status IN ('AVAILABLE', 'BORROWED', 'MAINTENANCE', 'LOST')),
    shelf_location VARCHAR(50),
    acquired_date  DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE IF NOT EXISTS members (
    member_id         SERIAL PRIMARY KEY,
    member_code       VARCHAR(30) NOT NULL UNIQUE,
    full_name         VARCHAR(120) NOT NULL,
    email             VARCHAR(150) NOT NULL UNIQUE,
    phone             VARCHAR(30) NOT NULL,
    address           VARCHAR(255) NOT NULL,
    registration_date DATE NOT NULL DEFAULT CURRENT_DATE,
    membership_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                      CHECK (membership_status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'))
);

CREATE TABLE IF NOT EXISTS loans (
    loan_id           SERIAL PRIMARY KEY,
    copy_id           INT NOT NULL REFERENCES book_copies(copy_id) ON DELETE RESTRICT,
    member_id         INT NOT NULL REFERENCES members(member_id) ON DELETE RESTRICT,
    issued_by_user_id INT REFERENCES users(user_id) ON DELETE SET NULL,
    borrow_date       DATE NOT NULL DEFAULT CURRENT_DATE,
    due_date          DATE NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                      CHECK (status IN ('ACTIVE', 'RETURNED', 'OVERDUE')),
    CONSTRAINT chk_loans_dates CHECK (due_date >= borrow_date)
);

-- Prevent issuing the same physical copy twice while an active or overdue loan exists
CREATE UNIQUE INDEX IF NOT EXISTS uq_active_loan_per_copy
    ON loans (copy_id)
    WHERE status IN ('ACTIVE', 'OVERDUE');

CREATE TABLE IF NOT EXISTS returns (
    return_id           SERIAL PRIMARY KEY,
    loan_id             INT NOT NULL UNIQUE REFERENCES loans(loan_id) ON DELETE RESTRICT,
    received_by_user_id INT REFERENCES users(user_id) ON DELETE SET NULL,
    return_date         DATE NOT NULL DEFAULT CURRENT_DATE,
    overdue_days        INT NOT NULL DEFAULT 0 CHECK (overdue_days >= 0),
    condition_notes     VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS fines (
    fine_id        SERIAL PRIMARY KEY,
    loan_id        INT NOT NULL UNIQUE REFERENCES loans(loan_id) ON DELETE RESTRICT,
    member_id      INT NOT NULL REFERENCES members(member_id) ON DELETE RESTRICT,
    overdue_days   INT NOT NULL CHECK (overdue_days > 0),
    amount         NUMERIC(10, 2) NOT NULL CHECK (amount >= 0),
    paid_amount    NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    status         VARCHAR(20) NOT NULL DEFAULT 'UNPAID'
                   CHECK (status IN ('UNPAID', 'PARTIAL', 'PAID', 'WAIVED')),
    assessed_date  DATE NOT NULL DEFAULT CURRENT_DATE,
    policy_applied VARCHAR(40) NOT NULL DEFAULT 'STANDARD',
    CONSTRAINT chk_fines_paid_amount CHECK (paid_amount >= 0 AND paid_amount <= amount)
);

CREATE TABLE IF NOT EXISTS fine_payments (
    payment_id          SERIAL PRIMARY KEY,
    fine_id             INT NOT NULL REFERENCES fines(fine_id) ON DELETE RESTRICT,
    received_by_user_id INT REFERENCES users(user_id) ON DELETE SET NULL,
    amount              NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
    payment_method      VARCHAR(30) NOT NULL DEFAULT 'CASH'
                        CHECK (payment_method IN ('CASH', 'CARD', 'TRANSFER')),
    payment_date        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    notes               VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS library_settings (
    setting_key   VARCHAR(60) PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL,
    description   VARCHAR(255),
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for common query and join paths
CREATE INDEX IF NOT EXISTS idx_books_title       ON books (title);
CREATE INDEX IF NOT EXISTS idx_books_author      ON books (author_id);
CREATE INDEX IF NOT EXISTS idx_books_category    ON books (category_id);
CREATE INDEX IF NOT EXISTS idx_copies_book_stat  ON book_copies (book_id, status);
CREATE INDEX IF NOT EXISTS idx_members_name      ON members (full_name);
CREATE INDEX IF NOT EXISTS idx_loans_member_stat ON loans (member_id, status);
CREATE INDEX IF NOT EXISTS idx_loans_due_date    ON loans (due_date);
CREATE INDEX IF NOT EXISTS idx_fines_member_stat ON fines (member_id, status);
