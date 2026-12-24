package com.library.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Fine {
    private int fineId;
    private int loanId;
    private int memberId;
    private String memberCode;
    private String memberName;
    private String bookTitle;
    private int overdueDays;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    private String status;
    private LocalDate assessedDate;
    private String policyApplied;

    public Fine() {
    }

    public BigDecimal getRemainingBalance() {
        BigDecimal total = amount != null ? amount : BigDecimal.ZERO;
        BigDecimal paid = paidAmount != null ? paidAmount : BigDecimal.ZERO;
        return total.subtract(paid).max(BigDecimal.ZERO);
    }

    public int getFineId() { return fineId; }
    public void setFineId(int fineId) { this.fineId = fineId; }

    public int getLoanId() { return loanId; }
    public void setLoanId(int loanId) { this.loanId = loanId; }

    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }

    public String getMemberCode() { return memberCode; }
    public void setMemberCode(String memberCode) { this.memberCode = memberCode; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public int getOverdueDays() { return overdueDays; }
    public void setOverdueDays(int overdueDays) { this.overdueDays = overdueDays; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getAssessedDate() { return assessedDate; }
    public void setAssessedDate(LocalDate assessedDate) { this.assessedDate = assessedDate; }

    public String getPolicyApplied() { return policyApplied; }
    public void setPolicyApplied(String policyApplied) { this.policyApplied = policyApplied; }
}
