package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.models.Member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MemberRepository {

    private Member mapMember(ResultSet results) throws SQLException {

        LibraryUser user = new LibraryUser(
                results.getString("userID"),
                results.getString("userName"),
                results.getString("firstName"),
                results.getString("lastName"),
                results.getString("email"),
                results.getString("phoneNumber"),
                results.getString("passwordHash"),
                results.getInt("roleID"),
                results.getObject("createdDate", LocalDate.class),
                results.getString("accountStatus")
        );

        Member member = new Member(
                results.getString("memberID"),
                results.getString("userID"),
                results.getInt("maxBooksAllowed"),
                results.getObject("registrationDate", LocalDate.class),
                results.getString("membershipStatus")
        );

        member.setLibraryUser(user);

        return member;
    }

    public List<Member> getAllMembers() throws SQLException {

        List<Member> members = new ArrayList<>();

        String sql = "SELECT m.memberID, m.userID, m.maxBooksAllowed, " +
                "m.registrationDate, m.membershipStatus, " +
                "u.userName, u.firstName, u.lastName, u.email, " +
                "u.phoneNumber, u.passwordHash, u.roleID, " +
                "u.createdDate, u.accountStatus " +
                "FROM Member m " +
                "INNER JOIN LibraryUser u ON m.userID = u.userID " +
                "ORDER BY u.lastName, u.firstName";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                members.add(mapMember(results));
            }
        }

        return members;
    }

    public void addMember(Member member) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            addMember(connection, member);
        }
    }

    public void addMember(Connection connection, Member member) throws SQLException {

        if (member.getUserID() == null || member.getUserID().isBlank()) {
            throw new SQLException("Member user ID is missing.");
        }

        String sql = "INSERT INTO Member " +
                "(userID, maxBooksAllowed, registrationDate, membershipStatus) " +
                "VALUES (?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, member.getUserID());
            statement.setInt(2, member.getMaxBooksAllowed());
            statement.setObject(3, member.getRegistrationDate());
            statement.setString(4, member.getMembershipStatus());

            statement.executeUpdate();
        }
    }

    public void updateMember(Member member) throws SQLException {

        String userSql = "UPDATE LibraryUser SET " +
                "firstName = ?, lastName = ?, email = ?, phoneNumber = ? " +
                "WHERE userID = ?";

        String memberSql = "UPDATE Member SET " +
                "membershipStatus = ? WHERE memberID = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(userSql)) {

                    statement.setString(1, member.getLibraryUser().getFirstName());
                    statement.setString(2, member.getLibraryUser().getLastName());
                    statement.setString(3, member.getLibraryUser().getEmail());
                    statement.setString(4, member.getLibraryUser().getPhoneNumber());
                    statement.setString(5, member.getUserID());

                    statement.executeUpdate();
                }

                try (PreparedStatement statement = connection.prepareStatement(memberSql)) {

                    statement.setString(1, member.getMembershipStatus());
                    statement.setString(2, member.getMemberID());

                    statement.executeUpdate();
                }

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void deleteMember(String memberID) throws SQLException {

        String userSql = "SELECT userID FROM Member WHERE memberID = ?";
        String transactionSql = "SELECT COUNT(*) FROM BorrowTransaction WHERE memberID = ?";
        String employeeSql = "SELECT COUNT(*) FROM Employee WHERE userID = ?";
        String deleteMemberSql = "DELETE FROM Member WHERE memberID = ?";
        String deleteUserSql = "DELETE FROM LibraryUser WHERE userID = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                String userID;

                // Find the LibraryUser associated with the member.
                try (PreparedStatement statement = connection.prepareStatement(userSql)) {

                    statement.setString(1, memberID);

                    try (ResultSet results = statement.executeQuery()) {

                        if (!results.next()) {
                            throw new SQLException("Member not found.");
                        }

                        userID = results.getString("userID");
                    }
                }

                // Prevent deletion if borrowing history exists.
                try (PreparedStatement statement = connection.prepareStatement(transactionSql)) {

                    statement.setString(1, memberID);

                    try (ResultSet results = statement.executeQuery()) {

                        if (results.next() && results.getInt(1) > 0) {
                            throw new SQLException(
                                    "Member cannot be deleted because borrowing history exists."
                            );
                        }
                    }
                }

                // Delete the Member record.
                try (PreparedStatement statement = connection.prepareStatement(deleteMemberSql)) {

                    statement.setString(1, memberID);
                    statement.executeUpdate();
                }

                // Only delete the LibraryUser if they are not also an employee.
                try (PreparedStatement statement = connection.prepareStatement(employeeSql)) {

                    statement.setString(1, userID);

                    try (ResultSet results = statement.executeQuery()) {

                        if (results.next() && results.getInt(1) == 0) {

                            try (PreparedStatement deleteUser = connection.prepareStatement(deleteUserSql)) {

                                deleteUser.setString(1, userID);
                                deleteUser.executeUpdate();
                            }
                        }
                    }
                }

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public List<Member> searchMembers(String searchTerm) throws SQLException {

        List<Member> members = new ArrayList<>();

        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return members;
        }

        String sql = "SELECT m.memberID, m.userID, m.maxBooksAllowed, " +
                "m.registrationDate, m.membershipStatus, " +
                "u.userName, u.firstName, u.lastName, u.email, " +
                "u.phoneNumber, u.passwordHash, u.roleID, " +
                "u.createdDate, u.accountStatus " +
                "FROM Member m " +
                "INNER JOIN LibraryUser u ON m.userID = u.userID " +
                "WHERE u.firstName LIKE ? " +
                "OR u.lastName LIKE ? " +
                "OR u.userName LIKE ? " +
                "OR u.email LIKE ? " +
                "ORDER BY u.lastName, u.firstName";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String searchPattern = "%" + searchTerm.trim() + "%";

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);
            statement.setString(3, searchPattern);
            statement.setString(4, searchPattern);

            try (ResultSet results = statement.executeQuery()) {

                while (results.next()) {
                    members.add(mapMember(results));
                }
            }
        }

        return members;
    }

    public String getMemberIDByUserID(String userID) throws SQLException {

        String sql = "SELECT memberID FROM Member WHERE userID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, userID);

            try (ResultSet results = statement.executeQuery()) {

                if (results.next()) {
                    return results.getString("memberID");
                }
            }
        }

        return null;
    }
}