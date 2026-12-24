package com.library.service;

import com.library.model.Loan;
import com.library.model.Member;
import com.library.repository.MemberRepository;
import com.library.service.contracts.MemberOperations;
import com.library.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;

/**
 * SRP service dedicated solely to library member lifecycle and validation.
 */
public class MemberService implements MemberOperations {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Override
    public List<Member> searchMembers(String keyword, String statusFilter) {
        return memberRepository.searchMembers(keyword, statusFilter);
    }

    @Override
    public int registerMember(Member member) {
        validateMemberInput(member);
        if (ValidationUtil.isBlank(member.getMemberCode())) {
            member.setMemberCode(memberRepository.generateNextMemberCode());
        }
        if (member.getRegistrationDate() == null) {
            member.setRegistrationDate(LocalDate.now());
        }
        if (ValidationUtil.isBlank(member.getMembershipStatus())) {
            member.setMembershipStatus("ACTIVE");
        }
        return memberRepository.createMember(member);
    }

    @Override
    public void updateMember(Member member) {
        if (member.getMemberId() <= 0) {
            throw new IllegalArgumentException("Valid member ID is required.");
        }
        validateMemberInput(member);
        memberRepository.updateMember(member);
    }

    @Override
    public void deactivateMember(int memberId) {
        memberRepository.deactivateMember(memberId);
    }

    @Override
    public void deleteMember(int memberId) {
        memberRepository.deleteMember(memberId);
    }

    @Override
    public List<Loan> loadMemberBorrowingHistory(int memberId) {
        return memberRepository.findBorrowingHistory(memberId);
    }

    private void validateMemberInput(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("Member details are required.");
        }
        ValidationUtil.requireNonBlank(member.getFullName(), "Full name");
        if (!ValidationUtil.isValidEmail(member.getEmail())) {
            throw new IllegalArgumentException("Please provide a valid email address.");
        }
        if (!ValidationUtil.isValidPhone(member.getPhone())) {
            throw new IllegalArgumentException("Please provide a valid phone number.");
        }
        ValidationUtil.requireNonBlank(member.getAddress(), "Address");
    }
}
