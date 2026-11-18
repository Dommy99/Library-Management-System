package com.librarymanagement.database;

import com.librarymanagement.models.Book;
import com.librarymanagement.repositories.BookRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class BookRepositoryTest {

    public static void main(String[] args) {

        BookRepository bookRepository = new BookRepository();

        try (Scanner scanner = new Scanner(System.in)) {

            System.out.print("Enter a title, author, ISBN, or genre to search: ");
            String searchTerm = scanner.nextLine();

            List<Book> books = bookRepository.searchBooks(searchTerm);

            if (books.isEmpty()) {
                System.out.println("No matching books found.");
            } else {
                System.out.println("\nSearch results:");

                for (Book book : books) {
                    System.out.println("Book ID: " + book.getBookID());
                    System.out.println("Title: " + book.getTitle());
                    System.out.println("Author: " + book.getAuthor());
                    System.out.println("ISBN: " + book.getISBN());
                    System.out.println("Genre ID: " + book.getGenreID());
                    System.out.println("----------------------------");
                }
            }

        } catch (SQLException e) {
            System.out.println("Unable to search books.");
            e.printStackTrace();
        }
    }
}
