package com.librarymanagement.services;

import com.librarymanagement.models.Book;
import com.librarymanagement.repositories.BookRepository;

import java.sql.SQLException;
import java.util.List;

public class BookService {

    private final BookRepository bookRepository;

    public BookService() {
        this.bookRepository = new BookRepository();
    }

    public List<Book> getAllBooks() throws SQLException {
        return bookRepository.getAllBooks();
    }

    public void addBook(Book book) throws SQLException {
        validateBook(book);
        bookRepository.addBook(book);
    }

    public void updateBook(Book book) throws SQLException {
        if (book.getBookID() == null || book.getBookID().isBlank()) {
            throw new IllegalArgumentException("Invalid book ID.");
        }

        validateBook(book);
        bookRepository.updateBook(book);
    }

    public void deleteBook(String bookID) throws SQLException {
        if (bookID == null || bookID.isBlank()) {
            throw new IllegalArgumentException("Invalid book ID.");
        }

        bookRepository.deleteBook(bookID);
    }

    public List<Book> searchBooks(String searchTerm) throws SQLException {
        return bookRepository.searchBooks(searchTerm);
    }

    private void validateBook(Book book) {

        if (book == null) {
            throw new IllegalArgumentException("Book information is required.");
        }

        if (book.getTitle() == null || book.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Book title is required.");
        }

        if (book.getAuthor() == null || book.getAuthor().trim().isEmpty()) {
            throw new IllegalArgumentException("Book author is required.");
        }

        if (book.getISBN() == null || book.getISBN().trim().isEmpty()) {
            throw new IllegalArgumentException("ISBN is required.");
        }

        if (book.getGenreID() == null || book.getGenreID().isBlank()) {
            throw new IllegalArgumentException("A valid genre is required.");
        }
    }
}
