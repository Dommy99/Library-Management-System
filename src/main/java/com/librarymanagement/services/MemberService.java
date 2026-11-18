package com.librarymanagement.services;

import com.librarymanagement.models.Member;
import com.librarymanagement.repositories.MemberRepository;
import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.repositories.LibraryUserRepository;

import java.sql.Connection;
import java.time.LocalDate;
import java.sql.SQLException;
import java.util.List;

public class MemberService {

    private final MemberRepository memberRepository;

    private final LibraryUserRepository libraryUserRepository =
            new LibraryUserRepository();

    private final PasswordService passwordService = new PasswordService();

    public MemberService() {
        this.memberRepository = new MemberRepository();
    }

    public List<Member> getAllMembers() throws SQLException {
        return memberRepository.getAllMembers();
    }

    public List<Member> searchMembers(String searchTerm) throws SQLException {
        return memberRepository.searchMembers(searchTerm);
    }

    public void addMember(Member member) throws SQLException {

        if (member == null) {
            throw new IllegalArgumentException("Member information is required.");
        }

        if (member.getUserID() == null || member.getUserID().isBlank()) {
            throw new IllegalArgumentException("A valid user ID is required.");
        }

        if (member.getMaxBooksAllowed() <= 0) {
            throw new IllegalArgumentException("Maximum books allowed must be greater than zero.");
        }

        if (member.getRegistrationDate() == null) {
            throw new IllegalArgumentException("Registration date is required.");
        }

        if (member.getMembershipStatus() == null ||
                member.getMembershipStatus().trim().isEmpty()) {
            throw new IllegalArgumentException("Membership status is required.");
        }

        memberRepository.addMember(member);
    }

    public void registerMember(LibraryUser user, Member member) throws SQLException {

        if (user == null || member == null) {
            throw new IllegalArgumentException("User and member information are required.");
        }

        if (user.getUserName() == null || user.getUserName().trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }

        if (user.getFirstName() == null || user.getFirstName().trim().isEmpty()) {
            throw new IllegalArgumentException("First name is required.");
        }

        if (user.getLastName() == null || user.getLastName().trim().isEmpty()) {
            throw new IllegalArgumentException("Last name is required.");
        }

        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email address is required.");
        }

        if (user.getPasswordHash() == null || user.getPasswordHash().trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }

        if (member.getMaxBooksAllowed() <= 0) {
            throw new IllegalArgumentException("Maximum books allowed must be greater than zero.");
        }

        user.setRoleID(libraryUserRepository.getRoleIDByName("Member"));
        user.setPasswordHash(passwordService.hashPassword(user.getPasswordHash()));

        if (user.getCreatedDate() == null) {
            user.setCreatedDate(LocalDate.now());
        }

        user.setAccountStatus("Active");
        member.setRegistrationDate(LocalDate.now());
        member.setMembershipStatus("Active");

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                String userID = libraryUserRepository.addLibraryUser(connection, user);
                
                if (userID == null || userID.isBlank()) {
                    throw new SQLException("Generated user ID is missing.");
                }

                member.setUserID(userID);
                memberRepository.addMember(connection, member);

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void updateMember(Member member) throws SQLException {
        if (member == null || member.getMemberID() == null ||
                member.getMemberID().isBlank()) {
            throw new IllegalArgumentException("A valid member is required.");
        }

        LibraryUser user = member.getLibraryUser();

        if (user == null ||
                user.getFirstName() == null || user.getFirstName().trim().isEmpty() ||
                user.getLastName() == null || user.getLastName().trim().isEmpty() ||
                user.getEmail() == null || user.getEmail().trim().isEmpty() ||
                member.getMembershipStatus() == null ||
                member.getMembershipStatus().trim().isEmpty()) {
            throw new IllegalArgumentException("All required member information must be provided.");
        }

        if (!member.getMembershipStatus().equals("Active") &&
                !member.getMembershipStatus().equals("Inactive")) {
            throw new IllegalArgumentException("Membership status must be Active or Inactive.");
        }

        memberRepository.updateMember(member);
    }

    public void deleteMember(String memberID) throws SQLException {
        if (memberID == null || memberID.isBlank()) {
            throw new IllegalArgumentException("A valid member ID is required.");
        }

        memberRepository.deleteMember(memberID);
    }

    public LibraryUser loginMember(String userName, String password) throws SQLException {
        if (userName == null || userName.trim().isEmpty()
                || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Username and password are required.");
        }

        LibraryUser user = libraryUserRepository.getLibraryUserByUsername(userName);

        if (user == null || !user.getAccountStatus().equalsIgnoreCase("Active")) {
            return null;
        }

        if (!passwordService.verifyPassword(password, user.getPasswordHash())) {
            return null;
        }

        return user;
    }

    public String getMemberIDByUserID(String userID) throws SQLException {
        if (userID == null || userID.isBlank()) {
            throw new IllegalArgumentException("Invalid User ID.");
        }

        return memberRepository.getMemberIDByUserID(userID);
    }
}
