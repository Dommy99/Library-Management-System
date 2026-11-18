package com.librarymanagement.database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;

public class DatabaseQueryTest {

    public static void main(String[] args) {

        String sql = "SELECT roleID, roleName, roleDescription FROM Role";

        System.out.println("Testing database query...");

        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(sql)) {

            System.out.println("Query successful!");
            System.out.println("\nRoles in database:");

            while (results.next()) {
                System.out.println(
                    results.getInt("roleID") + " | " +
                    results.getString("roleName") + " | " +
                    results.getString("roleDescription")
                );
            }

        } catch (SQLException e) {
            System.out.println("Query failed!");
            e.printStackTrace();
        }
    }
}
