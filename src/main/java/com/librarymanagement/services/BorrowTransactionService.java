package com.librarymanagement.services;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.BorrowTransaction;
import com.librarymanagement.repositories.BorrowTransactionRepository;
import com.librarymanagement.repositories.MemberRepository;
import com.librarymanagement.models.Member;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class BorrowTransactionService {

    private final BorrowTransactionRepository borrowTransactionRepository;
    private final MemberRepository memberRepository;

    public BorrowTransactionService() {
        this.borrowTransactionRepository = new BorrowTransactionRepository();
        this.memberRepository = new MemberRepository();
    }

    public String checkoutBook(String bookCopyID, String memberID) throws SQLException {

        if (bookCopyID == null || bookCopyID.isBlank()) {
            throw new IllegalArgumentException("A valid Book Copy ID is required.");
        }

        if (memberID == null || memberID.isBlank()) {
            throw new IllegalArgumentException("A valid Member ID is required.");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                List<Member> members = memberRepository.getAllMembers();

                Member selectedMember = null;

                for (Member member : members) {
                    if (member.getMemberID().equals(memberID)) {
                        selectedMember = member;
                        break;
                    }
                }

                if (selectedMember == null) {
                    throw new IllegalArgumentException("Member not found.");
                }

                if (!"Active".equalsIgnoreCase(selectedMember.getMembershipStatus())) {
                    throw new IllegalArgumentException(
                            "This member's membership is inactive. Checkout is not allowed.");
                }

                String availabilityStatus =
                        borrowTransactionRepository.getBookCopyStatus(connection, bookCopyID);

                if (availabilityStatus == null) {
                    throw new IllegalArgumentException("Book copy not found.");
                }

                if (!availabilityStatus.equalsIgnoreCase("Available")) {
                    throw new IllegalArgumentException("This book copy is not available.");
                }

                int activeBorrowCount =
                        borrowTransactionRepository.getActiveBorrowCount(connection, memberID);

                if (activeBorrowCount >= 4) {
                    throw new IllegalArgumentException(
                            "Member has already reached the 4-book borrowing limit.");
                }

                LocalDate borrowDate = LocalDate.now();
                LocalDate dueDate = borrowDate.plusDays(21);

                BorrowTransaction transaction = new BorrowTransaction();
                transaction.setBookCopyID(bookCopyID);
                transaction.setMemberID(memberID);
                transaction.setBorrowDate(borrowDate);
                transaction.setDueDate(dueDate);
                transaction.setRenewalCount(0);
                transaction.setRenewalsRemaining(2);
                transaction.setTransactionStatus("Borrowed");

                String transactionID =
                        borrowTransactionRepository.addBorrowTransaction(connection, transaction);

                borrowTransactionRepository.addInitialFine(connection, transactionID);

                borrowTransactionRepository.updateBookCopyStatus(
                        connection, bookCopyID, "Borrowed");

                connection.commit();

                return transactionID;

            } catch (SQLException | IllegalArgumentException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void returnBook(String bookCopyID) throws SQLException {
        if (bookCopyID == null || bookCopyID.isBlank()) {
            throw new IllegalArgumentException("A valid Book Copy ID is required.");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                BorrowTransaction transaction =
                        borrowTransactionRepository.getActiveTransaction(connection, bookCopyID);

                if (transaction == null) {
                    throw new IllegalArgumentException(
                            "No active borrowing transaction found for this book copy.");
                }

                LocalDate returnDate = LocalDate.now();
                int daysOverdue = (int) Math.max(
                        0, ChronoUnit.DAYS.between(transaction.getDueDate(), returnDate));

                BigDecimal fineAmount = new BigDecimal("0.50")
                        .multiply(BigDecimal.valueOf(daysOverdue));

                String fineStatus = daysOverdue > 0 ? "Unpaid" : "No Fine";

                borrowTransactionRepository.updateFine(
                        connection,
                        transaction.getTransactionID(),
                        fineAmount,
                        daysOverdue,
                        returnDate,
                        fineStatus
                );

                borrowTransactionRepository.returnBorrowTransaction(
                        connection, transaction.getTransactionID(), returnDate);

                borrowTransactionRepository.updateBookCopyStatus(
                        connection, bookCopyID, "Available");

                connection.commit();

            } catch (SQLException | IllegalArgumentException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void renewBook(String bookCopyID) throws SQLException {
        if (bookCopyID == null || bookCopyID.isBlank()) {
            throw new IllegalArgumentException("A valid Book Copy ID is required.");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                BorrowTransaction transaction =
                        borrowTransactionRepository.getActiveTransaction(connection, bookCopyID);

                if (transaction == null) {
                    throw new IllegalArgumentException(
                            "No active borrowing transaction found for this book copy.");
                }

                LocalDate renewalDate = LocalDate.now();

                if (!renewalDate.isBefore(transaction.getDueDate())) {
                    throw new IllegalArgumentException(
                            "Books can only be renewed before their due date.");
                }

                if (transaction.getRenewalsRemaining() <= 0) {
                    throw new IllegalArgumentException(
                            "This transaction has reached its maximum of 2 renewals.");
                }

                LocalDate newDueDate = transaction.getDueDate().plusDays(21);
                int renewalCount = transaction.getRenewalCount() + 1;
                int renewalsRemaining = transaction.getRenewalsRemaining() - 1;

                borrowTransactionRepository.addRenewal(
                        connection,
                        transaction.getTransactionID(),
                        renewalDate,
                        newDueDate
                );

                borrowTransactionRepository.updateRenewal(
                        connection,
                        transaction.getTransactionID(),
                        newDueDate,
                        renewalCount,
                        renewalsRemaining
                );

                connection.commit();

            } catch (SQLException | IllegalArgumentException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public List<BorrowTransaction> getAllBorrowTransactions() throws SQLException {
        return borrowTransactionRepository.getAllBorrowTransactions();
    }

    public List<BorrowTransaction> getBorrowingHistoryByMember(String memberID)
            throws SQLException {

        if (memberID == null || memberID.isBlank()) {
            throw new IllegalArgumentException("Invalid Member ID.");
        }

        updateOverdueFines(memberID);

        return borrowTransactionRepository.getBorrowingHistoryByMember(memberID);
    }

    private void updateOverdueFines(String memberID) throws SQLException {
        List<BorrowTransaction> transactions =
                borrowTransactionRepository.getBorrowingHistoryByMember(memberID);

        LocalDate today = LocalDate.now();

        for (BorrowTransaction transaction : transactions) {
            if (transaction.getReturnDate() == null
                    && today.isAfter(transaction.getDueDate())) {

                int daysOverdue = (int) ChronoUnit.DAYS.between(
                        transaction.getDueDate(), today);

                BigDecimal fineAmount = new BigDecimal("0.50")
                        .multiply(BigDecimal.valueOf(daysOverdue));

                borrowTransactionRepository.updateOverdueFine(
                        transaction.getTransactionID(),
                        fineAmount,
                        daysOverdue,
                        today,
                        "Unpaid");
            }
        }
    }

    public BigDecimal getOutstandingFineBalance(String memberID) throws SQLException {
        if (memberID == null || memberID.isBlank()) {
            throw new IllegalArgumentException("Invalid Member ID.");
        }

        updateOverdueFines(memberID);

        return borrowTransactionRepository.getOutstandingFineBalance(memberID);
    }

    public void recordFinePayment(String fineID) throws SQLException {
        if (fineID == null || fineID.isBlank()) {
            throw new IllegalArgumentException("Invalid Fine ID.");
        }

        borrowTransactionRepository.recordFinePayment(fineID, LocalDate.now());
    }
}
