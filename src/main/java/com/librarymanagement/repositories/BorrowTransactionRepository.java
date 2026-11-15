package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.BorrowTransaction;
import com.librarymanagement.models.Renewal;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BorrowTransactionRepository {

    public String addBorrowTransaction(Connection connection, BorrowTransaction transaction)
            throws SQLException {

        String sql = "INSERT INTO BorrowTransaction "
                + "(bookCopyID, memberID, borrowDate, dueDate, returnDate, "
                + "renewalCount, renewalsRemaining, transactionStatus) "
                + "OUTPUT INSERTED.transactionID "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.getBookCopyID());
            statement.setString(2, transaction.getMemberID());
            statement.setDate(3, java.sql.Date.valueOf(transaction.getBorrowDate()));
            statement.setDate(4, java.sql.Date.valueOf(transaction.getDueDate()));
            statement.setNull(5, Types.DATE);
            statement.setInt(6, transaction.getRenewalCount());
            statement.setInt(7, transaction.getRenewalsRemaining());
            statement.setString(8, transaction.getTransactionStatus());

            try (var results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getString("transactionID");
                }
            }
        }

        throw new SQLException("Unable to retrieve the new transaction ID.");
    }

    public void addInitialFine(Connection connection, String transactionID) throws SQLException {
        String sql = "INSERT INTO Fine "
                + "(transactionID, fineAmount, daysOverdue, dateCalculated, datePaid, fineStatus) "
                + "VALUES (?, 0.00, 0, ?, NULL, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, transactionID);
            statement.setDate(2, java.sql.Date.valueOf(LocalDate.now()));
            statement.setString(3, "No Fine");

            statement.executeUpdate();
        }
    }

    public String getBookCopyStatus(Connection connection, String bookCopyID) throws SQLException {
        String sql = "SELECT availabilityStatus FROM BookCopy WHERE bookCopyID = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookCopyID);

            try (var results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getString("availabilityStatus");
                }
            }
        }

        return null;
    }

    public int getActiveBorrowCount(Connection connection, String memberID) throws SQLException {
        String sql = "SELECT COUNT(*) FROM BorrowTransaction "
                + "WHERE memberID = ? AND returnDate IS NULL";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, memberID);

            try (var results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getInt(1);
                }
            }
        }

        return 0;
    }

    public void updateBookCopyStatus(Connection connection, String bookCopyID, String status)
            throws SQLException {

        String sql = "UPDATE BookCopy SET availabilityStatus = ? WHERE bookCopyID = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setString(2, bookCopyID);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Book copy not found.");
            }
        }
    }

    public BorrowTransaction getActiveTransaction(Connection connection, String bookCopyID)
            throws SQLException {

        String sql = "SELECT transactionID, bookCopyID, memberID, borrowDate, dueDate, "
                + "returnDate, renewalCount, renewalsRemaining, transactionStatus "
                + "FROM BorrowTransaction "
                + "WHERE bookCopyID = ? AND returnDate IS NULL";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, bookCopyID);

            try (var results = statement.executeQuery()) {
                if (results.next()) {
                    BorrowTransaction transaction = new BorrowTransaction();

                    transaction.setTransactionID(results.getString("transactionID"));
                    transaction.setBookCopyID(results.getString("bookCopyID"));
                    transaction.setMemberID(results.getString("memberID"));
                    transaction.setBorrowDate(results.getDate("borrowDate").toLocalDate());
                    transaction.setDueDate(results.getDate("dueDate").toLocalDate());

                    transaction.setRenewalCount(results.getInt("renewalCount"));
                    transaction.setRenewalsRemaining(results.getInt("renewalsRemaining"));
                    transaction.setTransactionStatus(results.getString("transactionStatus"));

                    return transaction;
                }
            }
        }

        return null;
    }

    public void returnBorrowTransaction(Connection connection, String transactionID,
                                        LocalDate returnDate) throws SQLException {

        String sql = "UPDATE BorrowTransaction "
                + "SET returnDate = ?, transactionStatus = 'Returned' "
                + "WHERE transactionID = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, java.sql.Date.valueOf(returnDate));
            statement.setString(2, transactionID);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Borrowing transaction not found.");
            }
        }
    }

    public void updateFine(Connection connection, String transactionID,
                           BigDecimal fineAmount, int daysOverdue,
                           LocalDate dateCalculated, String fineStatus)
            throws SQLException {

        String sql = "UPDATE Fine "
                + "SET fineAmount = ?, daysOverdue = ?, "
                + "dateCalculated = ?, "
                + "fineStatus = CASE "
                + "WHEN fineStatus = 'Paid' THEN 'Paid' "
                + "ELSE ? END "
                + "WHERE transactionID = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, fineAmount);
            statement.setInt(2, daysOverdue);
            statement.setDate(3, java.sql.Date.valueOf(dateCalculated));
            statement.setString(4, fineStatus);
            statement.setString(5, transactionID);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Fine record not found.");
            }
        }
    }

    public void addRenewal(Connection connection, String transactionID,
                           LocalDate renewalDate, LocalDate newDueDate)
            throws SQLException {

        String sql = "INSERT INTO Renewal (transactionID, renewalDate, newDueDate) "
                + "VALUES (?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, transactionID);
            statement.setDate(2, java.sql.Date.valueOf(renewalDate));
            statement.setDate(3, java.sql.Date.valueOf(newDueDate));

            statement.executeUpdate();
        }
    }

    public List<Renewal> getRenewalsByTransactionID(String transactionID) throws SQLException {
        List<Renewal> renewals = new ArrayList<>();

        String sql = "SELECT renewalID, transactionID, renewalDate, newDueDate "
                + "FROM Renewal WHERE transactionID = ? ORDER BY renewalID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transactionID);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    Renewal renewal = new Renewal();

                    renewal.setRenewalID(results.getString("renewalID"));
                    renewal.setTransactionID(results.getString("transactionID"));
                    renewal.setRenewalDate(results.getDate("renewalDate").toLocalDate());
                    renewal.setNewDueDate(results.getDate("newDueDate").toLocalDate());

                    renewals.add(renewal);
                }
            }
        }

        return renewals;
    }

    public void updateRenewal(Connection connection, String transactionID,
                              LocalDate newDueDate, int renewalCount,
                              int renewalsRemaining) throws SQLException {

        String sql = "UPDATE BorrowTransaction "
                + "SET dueDate = ?, renewalCount = ?, renewalsRemaining = ? "
                + "WHERE transactionID = ? AND returnDate IS NULL";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, java.sql.Date.valueOf(newDueDate));
            statement.setInt(2, renewalCount);
            statement.setInt(3, renewalsRemaining);
            statement.setString(4, transactionID);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Active borrowing transaction not found.");
            }
        }
    }

    public List<BorrowTransaction> getAllBorrowTransactions() throws SQLException {
        List<BorrowTransaction> transactions = new ArrayList<>();

        String sql = "SELECT bt.transactionID, bt.bookCopyID, "
                + "bt.memberID, bt.borrowDate, bt.dueDate, bt.returnDate, "
                + "bt.renewalCount, bt.renewalsRemaining, "
                + "bt.transactionStatus "
                + "FROM BorrowTransaction bt "
                + "JOIN BookCopy bc ON bt.bookCopyID = bc.bookCopyID "
                + "JOIN Member m ON bt.memberID = m.memberID "
                + "ORDER BY bt.transactionID";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             var results = statement.executeQuery()) {

            while (results.next()) {
                BorrowTransaction transaction = new BorrowTransaction();

                transaction.setTransactionID(results.getString("transactionID"));
                transaction.setBookCopyID(results.getString("bookCopyID"));
                transaction.setMemberID(results.getString("memberID"));
                transaction.setBorrowDate(results.getDate("borrowDate").toLocalDate());
                transaction.setDueDate(results.getDate("dueDate").toLocalDate());

                if (results.getDate("returnDate") != null) {
                    transaction.setReturnDate(results.getDate("returnDate").toLocalDate());
                }

                transaction.setRenewalCount(results.getInt("renewalCount"));
                transaction.setRenewalsRemaining(results.getInt("renewalsRemaining"));
                transaction.setTransactionStatus(results.getString("transactionStatus"));

                transactions.add(transaction);
            }
        }

        return transactions;
    }

    public List<BorrowTransaction> getBorrowingHistoryByMember(String memberID) throws SQLException {
        List<BorrowTransaction> transactions = new ArrayList<>();

        String sql = "SELECT bt.transactionID, bt.bookCopyID, b.title, bt.memberID, "
                + "bt.borrowDate, bt.dueDate, bt.returnDate, bt.renewalCount, "
                + "bt.renewalsRemaining, bt.transactionStatus, "
                + "f.fineID, f.fineAmount, f.daysOverdue, f.fineStatus "
                + "FROM BorrowTransaction bt "
                + "JOIN BookCopy bc ON bt.bookCopyID = bc.bookCopyID "
                + "JOIN Book b ON bc.bookID = b.bookID "
                + "LEFT JOIN Fine f ON bt.transactionID = f.transactionID "
                + "WHERE bt.memberID = ? "
                + "ORDER BY bt.borrowDate DESC, bt.transactionID DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, memberID);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    BorrowTransaction transaction = new BorrowTransaction();

                    transaction.setTransactionID(results.getString("transactionID"));
                    transaction.setBookCopyID(results.getString("bookCopyID"));
                    transaction.setBookTitle(results.getString("title"));
                    transaction.setMemberID(results.getString("memberID"));
                    transaction.setBorrowDate(results.getDate("borrowDate").toLocalDate());
                    transaction.setDueDate(results.getDate("dueDate").toLocalDate());

                    java.sql.Date returnDate = results.getDate("returnDate");
                    if (returnDate != null) {
                        transaction.setReturnDate(returnDate.toLocalDate());
                    }

                    transaction.setRenewalCount(results.getInt("renewalCount"));
                    transaction.setRenewalsRemaining(results.getInt("renewalsRemaining"));
                    transaction.setTransactionStatus(results.getString("transactionStatus"));
                    transaction.setFineID(results.getString("fineID"));
                    transaction.setFineAmount(results.getBigDecimal("fineAmount"));
                    transaction.setDaysOverdue(results.getInt("daysOverdue"));
                    transaction.setFineStatus(results.getString("fineStatus"));

                    transactions.add(transaction);
                }
            }
        }

        return transactions;
    }

    public void updateOverdueFine(String transactionID, BigDecimal fineAmount,
                                  int daysOverdue, LocalDate dateCalculated,
                                  String fineStatus) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                updateFine(connection, transactionID, fineAmount, daysOverdue,
                        dateCalculated, fineStatus);

                String sql = "UPDATE BorrowTransaction "
                        + "SET transactionStatus = 'Overdue' "
                        + "WHERE transactionID = ? AND returnDate IS NULL";

                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, transactionID);
                    statement.executeUpdate();
                }

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public BigDecimal getOutstandingFineBalance(String memberID) throws SQLException {
        String sql = "SELECT COALESCE(SUM(f.fineAmount), 0.00) AS outstandingBalance " +
                "FROM Fine f " +
                "JOIN BorrowTransaction bt ON f.transactionID = bt.transactionID " +
                "WHERE bt.memberID = ? AND f.fineStatus = 'Unpaid'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, memberID);

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getBigDecimal("outstandingBalance");
                }
            }
        }

        return BigDecimal.ZERO;
    }

    public void recordFinePayment(String fineID, LocalDate datePaid) throws SQLException {
        String sql = "UPDATE f "
                + "SET f.datePaid = ?, f.fineStatus = 'Paid' "
                + "FROM Fine f "
                + "INNER JOIN BorrowTransaction bt "
                + "ON f.transactionID = bt.transactionID "
                + "WHERE f.fineID = ? "
                + "AND f.fineStatus = 'Unpaid' "
                + "AND bt.returnDate IS NOT NULL";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, java.sql.Date.valueOf(datePaid));
            statement.setString(2, fineID);

            int rowsUpdated = statement.executeUpdate();

            if (rowsUpdated == 0) {
                throw new SQLException(
                        "Fine not found, book not returned, or fine has already been paid.");
            }
        }
    }
}
