
package com.librarymanagement.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:sqlserver://localhost\\SQLEXPRESS;"
          + "databaseName=LibraryManagementSystem;"
          + "integratedSecurity=true;"
          + "encrypt=true;"
          + "trustServerCertificate=true;";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName(
                "com.microsoft.sqlserver.jdbc.SQLServerDriver"
            );
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "SQL Server JDBC driver could not be loaded", e
            );
        }

        String url = System.getenv("LIBRARY_DB_URL");

        return DriverManager.getConnection(
            (url == null || url.isBlank()) ? DEFAULT_URL : url
        );
    }
}
