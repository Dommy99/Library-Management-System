package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Employee;
import com.librarymanagement.models.LibraryUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class EmployeeRepository {

    public List<Employee> getAllEmployees() throws SQLException {
        List<Employee> employees = new ArrayList<>();

        String sql = "SELECT e.employeeID, e.userID, e.position, e.hireDate, e.employeeStatus, " +
                "u.userName, u.firstName, u.lastName, u.email, u.phoneNumber, " +
                "u.passwordHash, u.roleID, u.createdDate, u.accountStatus " +
                "FROM Employee e " +
                "INNER JOIN LibraryUser u ON e.userID = u.userID " +
                "ORDER BY u.lastName, u.firstName";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                LibraryUser user = new LibraryUser(
                        results.getString("userID"),
                        results.getString("userName"),
                        results.getString("firstName"),
                        results.getString("lastName"),
                        results.getString("email"),
                        results.getString("phoneNumber"),
                        results.getString("passwordHash"),
                        results.getInt("roleID"),
                        results.getDate("createdDate").toLocalDate(),
                        results.getString("accountStatus")
                );

                Employee employee = new Employee(
                        results.getString("employeeID"),
                        results.getString("userID"),
                        results.getString("position"),
                        results.getDate("hireDate").toLocalDate()
                );

                employee.setEmployeeStatus(results.getString("employeeStatus"));
                employee.setLibraryUser(user);
                employees.add(employee);
            }
        }

        return employees;
    }

    public String getEmployeeIDByUserID(String userID) throws SQLException {
        String sql = "SELECT employeeID FROM Employee WHERE userID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, userID);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getString("employeeID");
                }
            }
        }

        return null;
    }

    public String addEmployee(Connection connection, Employee employee) throws SQLException {
        String sql = "INSERT INTO Employee (userID, position, hireDate, employeeStatus) " +
                "OUTPUT INSERTED.employeeID VALUES (?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, employee.getUserID());
            statement.setString(2, employee.getPosition());
            statement.setObject(3, employee.getHireDate());
            statement.setString(4, employee.getEmployeeStatus() == null
                    ? "Active" : employee.getEmployeeStatus());

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getString("employeeID");
                }
            }
        }

        throw new SQLException("Unable to create employee.");
    }

    public void updateEmployee(Employee employee) throws SQLException {
        String userSql = "UPDATE LibraryUser SET " +
                "firstName = ?, lastName = ?, email = ?, phoneNumber = ?, " +
                "accountStatus = ? WHERE userID = ?";

        String employeeSql = "UPDATE Employee SET " +
                "position = ?, employeeStatus = ? WHERE employeeID = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(userSql)) {
                    statement.setString(1, employee.getLibraryUser().getFirstName());
                    statement.setString(2, employee.getLibraryUser().getLastName());
                    statement.setString(3, employee.getLibraryUser().getEmail());
                    statement.setString(4, employee.getLibraryUser().getPhoneNumber());
                    statement.setString(5, employee.getLibraryUser().getAccountStatus());
                    statement.setString(6, employee.getUserID());

                    if (statement.executeUpdate() == 0) {
                        throw new SQLException("Employee user account not found.");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(employeeSql)) {
                    statement.setString(1, employee.getPosition());
                    statement.setString(2, employee.getEmployeeStatus());
                    statement.setString(3, employee.getEmployeeID());

                    if (statement.executeUpdate() == 0) {
                        throw new SQLException("Employee record not found.");
                    }
                }

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void deleteEmployee(String employeeID) throws SQLException {
        String userSql = "SELECT userID FROM Employee WHERE employeeID = ?";
        String memberSql = "SELECT COUNT(*) FROM Member WHERE userID = ?";
        String deleteEmployeeSql = "DELETE FROM Employee WHERE employeeID = ?";
        String deleteUserSql = "DELETE FROM LibraryUser WHERE userID = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                String userID;

                try (PreparedStatement statement = connection.prepareStatement(userSql)) {
                    statement.setString(1, employeeID);

                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            throw new SQLException("Employee not found.");
                        }

                        userID = results.getString("userID");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(deleteEmployeeSql)) {
                    statement.setString(1, employeeID);
                    statement.executeUpdate();
                }

                try (PreparedStatement statement = connection.prepareStatement(memberSql)) {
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

    public List<Employee> searchEmployees(String searchTerm) throws SQLException {
        List<Employee> employees = new ArrayList<>();

        String sql = "SELECT e.employeeID, e.userID, e.position, e.hireDate, e.employeeStatus, " +
                "u.userName, u.firstName, u.lastName, u.email, u.phoneNumber, " +
                "u.passwordHash, u.roleID, u.createdDate, u.accountStatus " +
                "FROM Employee e " +
                "INNER JOIN LibraryUser u ON e.userID = u.userID " +
                "WHERE u.firstName LIKE ? OR u.lastName LIKE ? " +
                "OR u.userName LIKE ? OR u.email LIKE ? " +
                "OR e.position LIKE ? " +
                "ORDER BY u.lastName, u.firstName";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String searchValue = "%" + searchTerm + "%";

            for (int i = 1; i <= 5; i++) {
                statement.setString(i, searchValue);
            }

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    LibraryUser user = new LibraryUser(
                            results.getString("userID"),
                            results.getString("userName"),
                            results.getString("firstName"),
                            results.getString("lastName"),
                            results.getString("email"),
                            results.getString("phoneNumber"),
                            results.getString("passwordHash"),
                            results.getInt("roleID"),
                            results.getDate("createdDate").toLocalDate(),
                            results.getString("accountStatus")
                    );

                    Employee employee = new Employee(
                            results.getString("employeeID"),
                            results.getString("userID"),
                            results.getString("position"),
                            results.getDate("hireDate").toLocalDate()
                    );

                    employee.setEmployeeStatus(results.getString("employeeStatus"));
                    employee.setLibraryUser(user);
                    employees.add(employee);
                }
            }
        }

        return employees;
    }
}
