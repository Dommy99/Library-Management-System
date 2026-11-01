package com.library.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public final class Database {
    private static final String URL = "jdbc:sqlite:data/library.db";
    private Database() {}

    public static Connection connect() throws Exception {
        Connection connection = DriverManager.getConnection(URL);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    public static void initialize() throws Exception {
        Files.createDirectories(Path.of("data"));
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS books (id INTEGER PRIMARY KEY AUTOINCREMENT, isbn TEXT UNIQUE, title TEXT NOT NULL, author TEXT NOT NULL, available_copies INTEGER NOT NULL DEFAULT 1 CHECK (available_copies >= 0))");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS members (id INTEGER PRIMARY KEY AUTOINCREMENT, full_name TEXT NOT NULL, email TEXT UNIQUE)");
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS loans (id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER NOT NULL REFERENCES books(id), member_id INTEGER NOT NULL REFERENCES members(id), borrowed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, returned_at TEXT)");
        }
    }
}
