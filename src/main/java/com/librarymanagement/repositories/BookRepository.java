package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BookRepository {

    public List<Book> getAllBooks() throws SQLException {

        List<Book> books = new ArrayList<>();

        String sql = "SELECT bookID, title, author, ISBN, genreID FROM Book "
            + "ORDER BY TRY_CAST(SUBSTRING(bookID, 2, LEN(bookID)) AS INT) ASC";

        try (Connection connection = DatabaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql);
            ResultSet results = statement.executeQuery()) {

            while (results.next()) {

                Book book = new Book(
                    results.getString("bookID"),
                    results.getString("title"),
                    results.getString("author"),
                    results.getString("ISBN"),
                    results.getString("genreID")
                );

                books.add(book);
            }
        }

        return books;
    }

    public void addBook(Book book) throws SQLException {

        String sql = "INSERT INTO Book (title, author, ISBN, genreID) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, book.getTitle());
            statement.setString(2, book.getAuthor());
            statement.setString(3, book.getISBN());
            statement.setString(4, book.getGenreID());

            statement.executeUpdate();
        }
    }

    public void updateBook(Book book) throws SQLException {

        String sql = "UPDATE Book SET title = ?, author = ?, ISBN = ?, genreID = ? WHERE bookID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, book.getTitle());
            statement.setString(2, book.getAuthor());
            statement.setString(3, book.getISBN());
            statement.setString(4, book.getGenreID());
            statement.setString(5, book.getBookID());

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated == 0) {
                throw new SQLException("Book not found.");
            }
        }
    }

    public void deleteBook(String bookID) throws SQLException {

        String sql = "DELETE FROM Book WHERE bookID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, bookID);

            int rowsDeleted = statement.executeUpdate();

            if (rowsDeleted == 0) {
                throw new SQLException("Book not found.");
            }
        }
    }

    public List<Book> searchBooks(String searchTerm) throws SQLException {

        List<Book> books = new ArrayList<>();

        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return books;
        }

        String sql = "SELECT b.bookID, b.title, b.author, b.ISBN, b.genreID " +
                    "FROM Book b " +
                    "INNER JOIN Genre g ON b.genreID = g.genreID " +
                    "WHERE b.title LIKE ? " +
                    "OR b.author LIKE ? " +
                    "OR b.ISBN LIKE ? " +
                    "OR g.genreName LIKE ? " +
                    "ORDER BY b.title";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String searchPattern = "%" + searchTerm.trim() + "%";

            statement.setString(1, searchPattern);
            statement.setString(2, searchPattern);
            statement.setString(3, searchPattern);
            statement.setString(4, searchPattern);

            try (ResultSet results = statement.executeQuery()) {

                while (results.next()) {

                    Book book = new Book(
                        results.getString("bookID"),
                        results.getString("title"),
                        results.getString("author"),
                        results.getString("ISBN"),
                        results.getString("genreID")
                    );

                    books.add(book);
                }
            }
        }

        return books;
    }
}
