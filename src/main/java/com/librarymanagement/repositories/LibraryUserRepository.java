package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.LibraryUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

public class LibraryUserRepository {

    public String addLibraryUser(LibraryUser user) throws SQLException {

        String sql = "INSERT INTO LibraryUser " +
                "(userName, firstName, lastName, email, phoneNumber, " +
                "passwordHash, roleID, createdDate, accountStatus) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getUserName());
            statement.setString(2, user.getFirstName());
            statement.setString(3, user.getLastName());
            statement.setString(4, user.getEmail());
            statement.setString(5, user.getPhoneNumber());
            statement.setString(6, user.getPasswordHash());
            statement.setInt(7, user.getRoleID());
            statement.setObject(8, user.getCreatedDate());
            statement.setString(9, user.getAccountStatus());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getString(1);
                }
            }
        }

        throw new SQLException("Unable to create library user.");
    }

    public LibraryUser getLibraryUserByID(String userID) throws SQLException {

        String sql = "SELECT userID, userName, firstName, lastName, email, " +
                "phoneNumber, passwordHash, roleID, createdDate, accountStatus " +
                "FROM LibraryUser WHERE userID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, userID);

            try (ResultSet results = statement.executeQuery()) {

                if (results.next()) {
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

                    return user;
                }
            }
        }

        return null;
    }

    public int getRoleIDByName(String roleName) throws SQLException {

        String sql = "SELECT roleID FROM Role WHERE roleName = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, roleName);

            try (ResultSet results = statement.executeQuery()) {

                if (results.next()) {
                    return results.getInt("roleID");
                }
            }
        }

        throw new SQLException("Role not found: " + roleName);
    }

    public String getRoleNameByID(int roleID) throws SQLException {

        String sql = "SELECT roleName FROM Role WHERE roleID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, roleID);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getString("roleName");
                }
            }
        }

        return null;
    }

    public String addLibraryUser(Connection connection, LibraryUser user) throws SQLException {

        String sql = "INSERT INTO LibraryUser " +
                "(userName, firstName, lastName, email, phoneNumber, " +
                "passwordHash, roleID, createdDate, accountStatus) " +
                "OUTPUT INSERTED.userID " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getUserName());
            statement.setString(2, user.getFirstName());
            statement.setString(3, user.getLastName());
            statement.setString(4, user.getEmail());
            statement.setString(5, user.getPhoneNumber());
            statement.setString(6, user.getPasswordHash());
            statement.setInt(7, user.getRoleID());
            statement.setObject(8, user.getCreatedDate());
            statement.setString(9, user.getAccountStatus());

            try (ResultSet results = statement.executeQuery()) {

                if (results.next()) {
                    return results.getString("userID");
                }
            }
        }

        throw new SQLException("Unable to retrieve generated library user ID.");
    }

    public LibraryUser getLibraryUserByUsername(String userName) throws SQLException {

        String sql = "SELECT userID, userName, firstName, lastName, email, " +
                "phoneNumber, passwordHash, roleID, createdDate, accountStatus " +
                "FROM LibraryUser WHERE userName = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, userName);

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    LibraryUser user = new LibraryUser();

                    user.setUserID(results.getString("userID"));
                    user.setUserName(results.getString("userName"));
                    user.setFirstName(results.getString("firstName"));
                    user.setLastName(results.getString("lastName"));
                    user.setEmail(results.getString("email"));
                    user.setPhoneNumber(results.getString("phoneNumber"));
                    user.setPasswordHash(results.getString("passwordHash"));
                    user.setRoleID(results.getInt("roleID"));
                    user.setCreatedDate(results.getDate("createdDate").toLocalDate());
                    user.setAccountStatus(results.getString("accountStatus"));

                    return user;
                }
            }
        }

        return null;
    }
}
