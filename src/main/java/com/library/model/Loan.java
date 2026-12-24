package com.library.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Loan {
    private int loanId;
    private int copyId;
    private String copyCode;
    private int bookId;
    private String bookTitle;
    private int memberId;
    private String memberCode;
    private String memberName;
    private Integer issuedByUserId;
    private String issuedByUsername;
    private LocalDate borrowDate;
    private LocalDate dueDate;
    private String status;

    public Loan() {
    }

    public boolean isOverdue() {
        return !"RETURNED".equalsIgnoreCase(status)
                && dueDate != null
                && LocalDate.now().isAfter(dueDate);
    }

    public int getOverdueDays() {
        if (dueDate == null || "RETURNED".equalsIgnoreCase(status)) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(dueDate, LocalDate.now());
        return days > 0 ? (int) days : 0;
    }

    public String getDisplayStatus() {
        return isOverdue() ? "OVERDUE" : status;
    }

    public int getLoanId() { return loanId; }
    public void setLoanId(int loanId) { this.loanId = loanId; }

    public int getCopyId() { return copyId; }
    public void setCopyId(int copyId) { this.copyId = copyId; }

    public String getCopyCode() { return copyCode; }
    public void setCopyCode(String copyCode) { this.copyCode = copyCode; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }

    public String getMemberCode() { return memberCode; }
    public void setMemberCode(String memberCode) { this.memberCode = memberCode; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public Integer getIssuedByUserId() { return issuedByUserId; }
    public void setIssuedByUserId(Integer issuedByUserId) { this.issuedByUserId = issuedByUserId; }

    public String getIssuedByUsername() { return issuedByUsername; }
    public void setIssuedByUsername(String issuedByUsername) { this.issuedByUsername = issuedByUsername; }

    public LocalDate getBorrowDate() { return borrowDate; }
    public void setBorrowDate(LocalDate borrowDate) { this.borrowDate = borrowDate; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
