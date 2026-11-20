package com.librarymanagement.database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

public class DatabaseConnectionTest {

    public static void main(String[] args) {

        System.out.println("Testing SQL Server connection...");

        try (Connection connection = DatabaseConnection.getConnection()) {

            DatabaseMetaData metadata = connection.getMetaData();

            System.out.println("Connection successful!");
            System.out.println("Database: " + connection.getCatalog());
            System.out.println("SQL Server: " + metadata.getDatabaseProductVersion());

        } catch (SQLException e) {

            System.out.println("Connection failed!");
            e.printStackTrace();
        }
    }
}
