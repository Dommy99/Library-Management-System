package com.librarymanagement.services;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Employee;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.repositories.EmployeeRepository;
import com.librarymanagement.repositories.LibraryUserRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final LibraryUserRepository libraryUserRepository =
            new LibraryUserRepository();

    private final PasswordService passwordService = new PasswordService();

    public EmployeeService() {
        employeeRepository = new EmployeeRepository();
    }

    public List<Employee> getAllEmployees() throws SQLException {
        return employeeRepository.getAllEmployees();
    }

    public List<Employee> searchEmployees(String searchTerm) throws SQLException {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a search term.");
        }

        return employeeRepository.searchEmployees(searchTerm);
    }

    public String getEmployeeIDByUserID(String userID) throws SQLException {
        if (userID == null || userID.isBlank()) {
            throw new IllegalArgumentException("Invalid User ID.");
        }

        return employeeRepository.getEmployeeIDByUserID(userID);
    }

    public LibraryUser loginEmployee(String userName, String password) throws SQLException {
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

    public void registerEmployee(LibraryUser user, Employee employee) throws SQLException {
        if (user == null || employee == null) {
            throw new IllegalArgumentException("Employee information is required.");
        }

        if (user.getUserName() == null || user.getUserName().trim().isEmpty() ||
                user.getFirstName() == null || user.getFirstName().trim().isEmpty() ||
                user.getLastName() == null || user.getLastName().trim().isEmpty() ||
                user.getEmail() == null || user.getEmail().trim().isEmpty() ||
                user.getPasswordHash() == null || user.getPasswordHash().trim().isEmpty() ||
                employee.getPosition() == null || employee.getPosition().trim().isEmpty()) {
            throw new IllegalArgumentException("All required employee information must be provided.");
        }

        user.setRoleID(libraryUserRepository.getRoleIDByName("Employee"));
        user.setPasswordHash(passwordService.hashPassword(user.getPasswordHash()));

        if (user.getCreatedDate() == null) {
            user.setCreatedDate(LocalDate.now());
        }

        user.setAccountStatus("Active");
        employee.setHireDate(LocalDate.now());

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                String userID = libraryUserRepository.addLibraryUser(connection, user);
                employee.setUserID(userID);

                employeeRepository.addEmployee(connection, employee);

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void updateEmployee(Employee employee) throws SQLException {
        if (employee == null || employee.getEmployeeID() == null ||
                employee.getEmployeeID().isBlank()) {
            throw new IllegalArgumentException("A valid employee is required.");
        }

        LibraryUser user = employee.getLibraryUser();

        if (user == null ||
                user.getFirstName() == null || user.getFirstName().trim().isEmpty() ||
                user.getLastName() == null || user.getLastName().trim().isEmpty() ||
                user.getEmail() == null || user.getEmail().trim().isEmpty() ||
                employee.getPosition() == null || employee.getPosition().trim().isEmpty() ||
                user.getAccountStatus() == null || user.getAccountStatus().trim().isEmpty()) {
            throw new IllegalArgumentException("All required employee information must be provided.");
        }

        if (!user.getAccountStatus().equals("Active") &&
                !user.getAccountStatus().equals("Inactive")) {
            throw new IllegalArgumentException("Account status must be Active or Inactive.");
        }

        employeeRepository.updateEmployee(employee);
    }

    public void deleteEmployee(String employeeID) throws SQLException {
        if (employeeID == null || employeeID.isBlank()) {
            throw new IllegalArgumentException("A valid Employee ID is required.");
        }

        employeeRepository.deleteEmployee(employeeID);
    }
}
