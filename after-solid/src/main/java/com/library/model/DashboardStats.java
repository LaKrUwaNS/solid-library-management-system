package com.library.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class DashboardStats {
    private int totalBooks;
    private int totalCopies;
    private int availableCopies;
    private int borrowedCopies;
    private int registeredMembers;
    private int overdueLoans;
    private BigDecimal outstandingFinesTotal;
    private Map<String, Integer> booksByCategory;
    private List<Loan> recentLoans;

    public DashboardStats() {
    }

    public int getTotalBooks() { return totalBooks; }
    public void setTotalBooks(int totalBooks) { this.totalBooks = totalBooks; }

    public int getTotalCopies() { return totalCopies; }
    public void setTotalCopies(int totalCopies) { this.totalCopies = totalCopies; }

    public int getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }

    public int getBorrowedCopies() { return borrowedCopies; }
    public void setBorrowedCopies(int borrowedCopies) { this.borrowedCopies = borrowedCopies; }

    public int getRegisteredMembers() { return registeredMembers; }
    public void setRegisteredMembers(int registeredMembers) { this.registeredMembers = registeredMembers; }

    public int getOverdueLoans() { return overdueLoans; }
    public void setOverdueLoans(int overdueLoans) { this.overdueLoans = overdueLoans; }

    public BigDecimal getOutstandingFinesTotal() { return outstandingFinesTotal; }
    public void setOutstandingFinesTotal(BigDecimal outstandingFinesTotal) { this.outstandingFinesTotal = outstandingFinesTotal; }

    public Map<String, Integer> getBooksByCategory() { return booksByCategory; }
    public void setBooksByCategory(Map<String, Integer> booksByCategory) { this.booksByCategory = booksByCategory; }

    public List<Loan> getRecentLoans() { return recentLoans; }
    public void setRecentLoans(List<Loan> recentLoans) { this.recentLoans = recentLoans; }
}
