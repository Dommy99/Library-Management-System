package com.librarymanagement.services;

import com.librarymanagement.models.BookCopy;
import com.librarymanagement.repositories.BookCopyRepository;

import java.sql.SQLException;
import java.util.List;

public class BookCopyService {

    private final BookCopyRepository bookCopyRepository;

    public BookCopyService() {
        this.bookCopyRepository = new BookCopyRepository();
    }

    public List<BookCopy> getAllBookCopies() throws SQLException {
        return bookCopyRepository.getAllBookCopies();
    }

    public void addBookCopy(BookCopy bookCopy) throws SQLException {
        if (bookCopy == null) {
            throw new IllegalArgumentException("Book copy information is required.");
        }

        if (bookCopy.getBookID() == null || bookCopy.getBookID().isBlank()) {
            throw new IllegalArgumentException("A valid Book ID is required.");
        }

        if (bookCopy.getBarcode() == null || bookCopy.getBarcode().trim().isEmpty()) {
            throw new IllegalArgumentException("Barcode is required.");
        }

        bookCopy.setBarcode(bookCopy.getBarcode().trim());
        bookCopy.setAvailabilityStatus("Available");

        bookCopyRepository.addBookCopy(bookCopy);
    }

    public boolean updateBookCopy(BookCopy bookCopy) throws SQLException {
        if (bookCopy == null) {
            throw new IllegalArgumentException("Book copy information is required.");
        }

        if (bookCopy.getBookCopyID() == null || bookCopy.getBookCopyID().isBlank()) {
            throw new IllegalArgumentException("A valid Book Copy ID is required.");
        }

        if (bookCopy.getBarcode() == null || bookCopy.getBarcode().trim().isEmpty()) {
            throw new IllegalArgumentException("Barcode is required.");
        }

        bookCopy.setBarcode(bookCopy.getBarcode().trim());

        return bookCopyRepository.updateBookCopy(bookCopy);
    }

    public boolean deleteBookCopy(String bookCopyID) throws SQLException {
        if (bookCopyID == null || bookCopyID.isBlank()) {
            throw new IllegalArgumentException("A valid Book Copy ID is required.");
        }

        return bookCopyRepository.deleteBookCopy(bookCopyID.trim());
    }
}
