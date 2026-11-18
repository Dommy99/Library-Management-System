package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.BookCopy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BookCopyRepository {

    public List<BookCopy> getAllBookCopies() throws SQLException {
        List<BookCopy> bookCopies = new ArrayList<>();

        String sql = "SELECT bc.bookCopyID, bc.bookID, "
                + "bc.barcode, bc.availabilityStatus "
                + "FROM BookCopy bc "
                + "INNER JOIN Book b ON bc.bookID = b.bookID "
                + "ORDER BY bc.bookCopyID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                BookCopy bookCopy = new BookCopy(
                        results.getString("bookCopyID"),
                        results.getString("bookID"),
                        results.getString("barcode"),
                        results.getString("availabilityStatus")
                );

                bookCopies.add(bookCopy);
            }
        }

        return bookCopies;
    }

    public void addBookCopy(BookCopy bookCopy) throws SQLException {
        String sql = "INSERT INTO BookCopy (bookID, barcode, availabilityStatus) "
                   + "VALUES (?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, bookCopy.getBookID());
            statement.setString(2, bookCopy.getBarcode());
            statement.setString(3, bookCopy.getAvailabilityStatus());

            statement.executeUpdate();
        }
    }

    public boolean updateBookCopy(BookCopy bookCopy) throws SQLException {
        String sql = "UPDATE BookCopy "
                   + "SET barcode = ? "
                   + "WHERE bookCopyID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, bookCopy.getBarcode());
            statement.setString(2, bookCopy.getBookCopyID());

            return statement.executeUpdate() > 0;
        }
    }

    public boolean deleteBookCopy(String bookCopyID) throws SQLException {
        String sql = "DELETE FROM BookCopy "
                   + "WHERE bookCopyID = ? "
                   + "AND availabilityStatus = 'Available' "
                   + "AND NOT EXISTS ("
                   + "SELECT 1 FROM BorrowTransaction bt "
                   + "WHERE bt.bookCopyID = BookCopy.bookCopyID"
                   + ")";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, bookCopyID);

            return statement.executeUpdate() > 0;
        }
    }
}
