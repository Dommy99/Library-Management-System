package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BookRepository {

    public List<Book> getAllBooks() throws SQLException {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT bookID, title, author, ISBN, genreID FROM dbo.Book "
                + "ORDER BY TRY_CAST(SUBSTRING(bookID, 2, LEN(bookID)) AS INT) ASC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                books.add(new Book(
                        results.getString("bookID"),
                        results.getString("title"),
                        results.getString("author"),
                        results.getString("ISBN"),
                        results.getString("genreID")
                ));
            }
        }
        return books;
    }

    // Preserved for existing Java callers. This creates a title without physical copies.
    public void addBook(Book book) throws SQLException {
        addBookWithCopies(book, 0);
    }

    /**
     * Add a title and its copies in one transaction. SQL Server supplies the
     * B-prefixed bookID and BC-prefixed bookCopyIDs from existing defaults.
     * Unique printable barcodes are supplied here because barcode has no default.
     */
    public String addBookWithCopies(Book book, int copyCount) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM dbo.Book WHERE ISBN = ?";
        String insertBookSql = "INSERT INTO dbo.Book (title, author, ISBN, genreID) "
                + "OUTPUT INSERTED.bookID VALUES (?, ?, ?, ?)";
        String insertCopySql = "INSERT INTO dbo.BookCopy (bookID, barcode) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement check = connection.prepareStatement(checkSql)) {
                    check.setString(1, book.getISBN());
                    try (ResultSet results = check.executeQuery()) {
                        if (results.next() && results.getInt(1) > 0) {
                            throw new SQLException("A book with that ISBN already exists.", "23505");
                        }
                    }
                }

                String bookID;
                try (PreparedStatement statement = connection.prepareStatement(insertBookSql)) {
                    statement.setString(1, book.getTitle());
                    statement.setString(2, book.getAuthor());
                    statement.setString(3, book.getISBN());
                    statement.setString(4, book.getGenreID());
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("Could not retrieve the new book ID.");
                        }
                        bookID = result.getString(1);
                    }
                }

                if (copyCount > 0) {
                    try (PreparedStatement statement = connection.prepareStatement(insertCopySql)) {
                        for (int i = 0; i < copyCount; i++) {
                            // UUID makes each physical copy barcode unique.
                            String barcode = "LMS-" + bookID + "-" + UUID.randomUUID();
                            statement.setString(1, bookID);
                            statement.setString(2, barcode);
                            statement.addBatch();
                            if ((i + 1) % 250 == 0) {
                                statement.executeBatch();
                            }
                        }
                        statement.executeBatch();
                    }
                }

                connection.commit();
                return bookID;
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void updateBook(Book book) throws SQLException {
        String sql = "UPDATE dbo.Book SET title = ?, author = ?, ISBN = ?, genreID = ? WHERE bookID = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, book.getTitle());
            statement.setString(2, book.getAuthor());
            statement.setString(3, book.getISBN());
            statement.setString(4, book.getGenreID());
            statement.setString(5, book.getBookID());
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Book not found.");
            }
        }
    }


    /**
     * Update a book and adjust its number of physical copies atomically.
     * Only available copies with NO borrowing history can be removed.
     * This avoids losing current loans or historical transactions.
     */
    public void updateBookWithCopies(Book book, int desiredCopies) throws SQLException {
        String duplicateSql = "SELECT COUNT(*) FROM dbo.Book WHERE ISBN = ? AND bookID <> ?";
        String updateSql = "UPDATE dbo.Book SET title = ?, author = ?, ISBN = ?, genreID = ? WHERE bookID = ?";
        String countSql = "SELECT COUNT(*) FROM dbo.BookCopy WITH (UPDLOCK, HOLDLOCK) WHERE bookID = ?";
        String insertSql = "INSERT INTO dbo.BookCopy (bookID, barcode) VALUES (?, ?)";
        String eligibleSql = "SELECT c.bookCopyID FROM dbo.BookCopy c WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE c.bookID = ? AND c.availabilityStatus = 'Available' "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.BorrowTransaction t WHERE t.bookCopyID = c.bookCopyID) "
                + "ORDER BY TRY_CAST(SUBSTRING(c.bookCopyID, 3, LEN(c.bookCopyID)) AS INT), c.bookCopyID";
        String deleteSql = "DELETE c FROM dbo.BookCopy AS c WHERE c.bookCopyID = ? "
                + "AND c.availabilityStatus = 'Available' "
                + "AND NOT EXISTS (SELECT 1 FROM dbo.BorrowTransaction t "
                + "WHERE t.bookCopyID = c.bookCopyID)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement check = connection.prepareStatement(duplicateSql)) {
                    check.setString(1, book.getISBN());
                    check.setString(2, book.getBookID());
                    try (ResultSet result = check.executeQuery()) {
                        if (result.next() && result.getInt(1) > 0) {
                            throw new SQLException("A different book already uses that ISBN.", "23505");
                        }
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setString(1, book.getTitle());
                    statement.setString(2, book.getAuthor());
                    statement.setString(3, book.getISBN());
                    statement.setString(4, book.getGenreID());
                    statement.setString(5, book.getBookID());
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Book not found.", "02000");
                    }
                }

                int currentCopies;
                try (PreparedStatement statement = connection.prepareStatement(countSql)) {
                    statement.setString(1, book.getBookID());
                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        currentCopies = result.getInt(1);
                    }
                }

                if (desiredCopies > currentCopies) {
                    try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                        for (int i = 0; i < desiredCopies - currentCopies; i++) {
                            statement.setString(1, book.getBookID());
                            statement.setString(2, "LMS-" + book.getBookID() + "-" + UUID.randomUUID());
                            statement.addBatch();
                            if ((i + 1) % 250 == 0) statement.executeBatch();
                        }
                        statement.executeBatch();
                    }
                } else if (desiredCopies < currentCopies) {
                    int toRemove = currentCopies - desiredCopies;
                    List<String> eligible = new ArrayList<>();
                    try (PreparedStatement statement = connection.prepareStatement(eligibleSql)) {
                        statement.setString(1, book.getBookID());
                        try (ResultSet result = statement.executeQuery()) {
                            while (result.next() && eligible.size() < toRemove) {
                                eligible.add(result.getString(1));
                            }
                        }
                    }
                    if (eligible.size() < toRemove) {
                        throw new SQLException(
                                "Cannot reduce copies: not enough available copies without borrowing history.",
                                "45000");
                    }
                    try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
                        for (String copyID : eligible) {
                            statement.setString(1, copyID);
                            if (statement.executeUpdate() != 1) {
                                throw new SQLException("A copy changed during editing. Please retry.", "45000");
                            }
                        }
                    }
                }

                connection.commit();
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    /**
     * Remove a title and its physical copies atomically only when ALL copies
     * are currently Available and NONE has ever been referenced by a loan.
     * Borrowing history is never deleted or changed by this operation.
     */
    public void deleteBook(String bookID) throws SQLException {
        String lockBookSql = "SELECT bookID FROM dbo.Book WITH (UPDLOCK, HOLDLOCK) WHERE bookID = ?";
        String unsafeCopiesSql = "SELECT COUNT(*) FROM dbo.BookCopy c WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE c.bookID = ? AND (c.availabilityStatus <> 'Available' "
                + "OR EXISTS (SELECT 1 FROM dbo.BorrowTransaction t WITH (HOLDLOCK) "
                + "WHERE t.bookCopyID = c.bookCopyID))";
        String removeCopiesSql = "DELETE FROM dbo.BookCopy WHERE bookID = ?";
        String removeBookSql = "DELETE FROM dbo.Book WHERE bookID = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            connection.setAutoCommit(false);
            try {
                // Lock the title and fail cleanly if it does not exist.
                try (PreparedStatement statement = connection.prepareStatement(lockBookSql)) {
                    statement.setString(1, bookID);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("Book not found.", "02000");
                        }
                    }
                }

                // Prevent deleting borrowed, unavailable, or historically loaned copies.
                try (PreparedStatement statement = connection.prepareStatement(unsafeCopiesSql)) {
                    statement.setString(1, bookID);
                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        if (result.getInt(1) != 0) {
                            throw new SQLException(
                                    "Cannot delete this book: one or more copies are unavailable "
                                    + "or have borrowing history.", "45000");
                        }
                    }
                }

                // No borrowing history exists. Remove dependent copies before the title.
                try (PreparedStatement statement = connection.prepareStatement(removeCopiesSql)) {
                    statement.setString(1, bookID);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(removeBookSql)) {
                    statement.setString(1, bookID);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Book not found.", "02000");
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<Book> searchBooks(String searchTerm) throws SQLException {
        List<Book> books = new ArrayList<>();
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return books;
        }
        String sql = "SELECT b.bookID, b.title, b.author, b.ISBN, b.genreID "
                + "FROM dbo.Book b INNER JOIN dbo.Genre g ON b.genreID = g.genreID "
                + "WHERE b.title LIKE ? OR b.author LIKE ? OR b.ISBN LIKE ? "
                + "OR g.genreName LIKE ? ORDER BY b.title";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            String pattern = "%" + searchTerm.trim() + "%";
            for (int i = 1; i <= 4; i++) {
                statement.setString(i, pattern);
            }
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    books.add(new Book(
                            results.getString("bookID"),
                            results.getString("title"),
                            results.getString("author"),
                            results.getString("ISBN"),
                            results.getString("genreID")
                    ));
                }
            }
        }
        return books;
    }
}
