package com.librarymanagement.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String SERVER =
            System.getenv().getOrDefault("DB_SERVER", "localhost\\SQLEXPRESS");

    private static final String URL =
            "jdbc:sqlserver://" + SERVER + ";"
            + "databaseName=LibraryManagementSystem;"
            + "integratedSecurity=true;"
            + "encrypt=true;"
            + "trustServerCertificate=true;";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }
}
