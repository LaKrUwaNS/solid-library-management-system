package com.library.service.contracts;

import com.library.model.Loan;
import com.library.model.Member;

import java.util.List;

/**
 * ISP-compliant contract dedicated strictly to member management.
 */
public interface MemberOperations {
    List<Member> searchMembers(String keyword, String statusFilter);

    int registerMember(Member member);

    void updateMember(Member member);

    void deactivateMember(int memberId);

    void deleteMember(int memberId);

    List<Loan> loadMemberBorrowingHistory(int memberId);
}
