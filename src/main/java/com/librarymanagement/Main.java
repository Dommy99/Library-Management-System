package com.librarymanagement;

import com.librarymanagement.models.Book;
import com.librarymanagement.models.BookCopy;
import com.librarymanagement.models.BorrowTransaction;
import com.librarymanagement.models.Employee;
import com.librarymanagement.models.Genre;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.models.Member;
import com.librarymanagement.repositories.LibraryUserRepository;
import com.librarymanagement.services.BookCopyService;
import com.librarymanagement.services.BookService;
import com.librarymanagement.services.BorrowTransactionService;
import com.librarymanagement.services.EmployeeService;
import com.librarymanagement.services.GenreService;
import com.librarymanagement.services.MemberService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final BookService bookService = new BookService();
    private static final GenreService genreService = new GenreService();
    private static final MemberService memberService = new MemberService();
    private static final EmployeeService employeeService = new EmployeeService();
    private static final LibraryUserRepository libraryUserRepository =
            new LibraryUserRepository();
    private static final BookCopyService bookCopyService = new BookCopyService();
    private static final BorrowTransactionService borrowTransactionService =
            new BorrowTransactionService();

    private static String loggedInMemberID = null;
    private static String loggedInRole = "";
    private static String loggedInEmployeeID = null;

    public static void main(String[] args) {

        boolean running = true;

        while (running) {

            System.out.println("\n===== Library Management System =====");
            System.out.println("1. View All Books");
            System.out.println("2. Search Books");

            if (loggedInRole.equals("Employee") || loggedInRole.equals("Admin")) {
                System.out.println("3. Add Book");
                System.out.println("4. Update Book");
                System.out.println("5. Delete Book");
                System.out.println("6. View All Members");
                System.out.println("7. Search Members");
                System.out.println("8. Register Member");
                System.out.println("9. Update Member");
                System.out.println("10. Delete Member");
            }

            if (loggedInRole.equals("Admin")) {
                System.out.println("11. View All Employees");
                System.out.println("12. Search Employees");
                System.out.println("13. Register Employee");
                System.out.println("14. Update Employee");
                System.out.println("15. Delete Employee");
            }

            if (loggedInRole.equals("Employee") || loggedInRole.equals("Admin")) {
                System.out.println("16. View All Book Copies");
                System.out.println("17. Add Book Copy");
                System.out.println("18. Checkout Book");
                System.out.println("19. Return Book");
                System.out.println("20. Renew Book");
                System.out.println("21. View All Borrowing Transactions");
                System.out.println("22. View Member Borrowing History");
                System.out.println("23. Record Fine Payment");
                System.out.println("29. Update Book Copy");
                System.out.println("30. Delete Book Copy");
            }

            if (loggedInRole.isEmpty()) {
                System.out.println("24. Member Login");
                System.out.println("27. Employee Login");
            }

            if (loggedInRole.equals("Member")) {
                System.out.println("25. View My Borrowing History");
                System.out.println("26. Member Logout");
            }

            if (loggedInRole.equals("Employee") || loggedInRole.equals("Admin")) {
                System.out.println("28. Employee Logout");
            }

            System.out.println("0. Exit");
            System.out.print("Select an option: ");

            String choice = scanner.nextLine().trim();

            try {
                if (!choice.matches("\\d+")) {
                    System.out.println("Invalid selection. Please enter a number.");
                    continue;
                }

                if (!hasAccess(choice)) {
                    System.out.println("You do not have permission to access this option.");
                    continue;
                }

                switch (choice) {
                    case "1":
                        viewAllBooks();
                        break;
                    case "2":
                        searchBooks();
                        break;
                    case "3":
                        addBook();
                        break;
                    case "4":
                        updateBook();
                        break;
                    case "5":
                        deleteBook();
                        break;
                    case "6":
                        viewAllMembers();
                        break;
                    case "7":
                        searchMembers();
                        break;
                    case "8":
                        registerMember();
                        break;
                    case "9":
                        updateMember();
                        break;
                    case "10":
                        deleteMember();
                        break;
                    case "11":
                        viewAllEmployees();
                        break;
                    case "12":
                        searchEmployees();
                        break;
                    case "13":
                        registerEmployee();
                        break;
                    case "14":
                        updateEmployee();
                        break;
                    case "15":
                        deleteEmployee();
                        break;
                    case "16":
                        viewAllBookCopies();
                        break;
                    case "17":
                        addBookCopy();
                        break;
                    case "18":
                        checkoutBook();
                        break;
                    case "19":
                        returnBook();
                        break;
                    case "20":
                        renewBook();
                        break;
                    case "21":
                        viewAllBorrowTransactions();
                        break;
                    case "22":
                        viewMemberBorrowingHistory();
                        break;
                    case "23":
                        recordFinePayment();
                        break;
                    case "24":
                        memberLogin();
                        break;
                    case "25":
                        viewMyBorrowingHistory();
                        break;
                    case "26":
                        memberLogout();
                        break;
                    case "27":
                        employeeLogin();
                        break;
                    case "28":
                        employeeLogout();
                        break;
                    case "29":
                        updateBookCopy();
                        break;
                    case "30":
                        deleteBookCopy();
                        break;
                    case "0":
                        running = false;
                        System.out.println("Exiting Library Management System.");
                        break;
                    default:
                        System.out.println("Invalid selection. Please try again.");
                }

            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }

        scanner.close();
    }

    private static void viewAllBooks() throws SQLException {
        List<Book> books = bookService.getAllBooks();
        displayBooks(books);
    }

    private static void searchBooks() throws SQLException {
        System.out.print("\nEnter title, author, ISBN, or genre: ");
        String searchTerm = scanner.nextLine();

        List<Book> books = bookService.searchBooks(searchTerm);
        displayBooks(books);
    }

    private static void addBook() throws SQLException {

        System.out.println("\n===== Add Book =====");

        System.out.print("Enter title: ");
        String title = scanner.nextLine();

        System.out.print("Enter author: ");
        String author = scanner.nextLine();

        System.out.print("Enter ISBN: ");
        String isbn = scanner.nextLine();

        List<Genre> genres = genreService.getAllGenres();

        if (genres.isEmpty()) {
            System.out.println("No genres are available. Add a genre before adding a book.");
            return;
        }

        System.out.println("\nAvailable Genres:");

        for (Genre genre : genres) {
            System.out.println(genre.getGenreID() + " - " + genre.getGenreName());
        }

        System.out.print("Select Genre ID (example: G1): ");
        String genreID = scanner.nextLine().trim().toUpperCase();

        Genre selectedGenre = genres.stream()
                .filter(genre -> genre.getGenreID().equalsIgnoreCase(genreID))
                .findFirst()
                .orElse(null);

        if (selectedGenre == null) {
            throw new IllegalArgumentException("The selected genre does not exist.");
        }

        Book book = new Book(
                null, title, author, isbn, selectedGenre.getGenreID()
        );

        bookService.addBook(book);

        System.out.println("\nBook added successfully.");
    }

    private static void updateBook() throws SQLException {

        System.out.println("\n===== Update Book =====");

        List<Book> books = bookService.getAllBooks();

        if (books.isEmpty()) {
            System.out.println("No books are available to update.");
            return;
        }

        displayBooks(books);

        System.out.print("\nEnter the Book ID to update (example: B1): ");
        String bookID = scanner.nextLine().trim().toUpperCase();

        Book selectedBook = books.stream()
                .filter(book -> book.getBookID().equalsIgnoreCase(bookID))
                .findFirst()
                .orElse(null);

        if (selectedBook == null) {
            System.out.println("Book not found.");
            return;
        }

        System.out.println("\nCurrent Book Information");
        System.out.println("Title: " + selectedBook.getTitle());
        System.out.println("Author: " + selectedBook.getAuthor());
        System.out.println("ISBN: " + selectedBook.getISBN());

        List<Genre> genres = genreService.getAllGenres();

        Genre currentGenre = genres.stream()
                .filter(genre -> genre.getGenreID().equalsIgnoreCase(selectedBook.getGenreID()))
                .findFirst()
                .orElse(null);

        System.out.println("Genre: " +
                (currentGenre != null ? currentGenre.getGenreName() : "Unknown"));

        System.out.println("\nEnter the updated book information.");

        System.out.print("Title: ");
        String title = scanner.nextLine();

        System.out.print("Author: ");
        String author = scanner.nextLine();

        System.out.print("ISBN: ");
        String isbn = scanner.nextLine();

        System.out.println("\nAvailable Genres:");

        for (Genre genre : genres) {
            System.out.println(genre.getGenreID() + " - " + genre.getGenreName());
        }

        System.out.print("Select Genre ID (example: G1): ");
        String genreID = scanner.nextLine().trim().toUpperCase();

        Genre selectedGenre = genres.stream()
                .filter(genre -> genre.getGenreID().equalsIgnoreCase(genreID))
                .findFirst()
                .orElse(null);

        if (selectedGenre == null) {
            throw new IllegalArgumentException("The selected genre does not exist.");
        }

        Book updatedBook = new Book(
                selectedBook.getBookID(),
                title,
                author,
                isbn,
                selectedGenre.getGenreID()
        );

        bookService.updateBook(updatedBook);

        System.out.println("\nBook updated successfully.");
    }

    private static void deleteBook() throws SQLException {

        System.out.println("\n===== Delete Book =====");

        List<Book> books = bookService.getAllBooks();

        if (books.isEmpty()) {
            System.out.println("No books are available to delete.");
            return;
        }

        displayBooks(books);

        System.out.print("\nEnter the Book ID to delete (example: B1): ");
        String bookID = scanner.nextLine().trim().toUpperCase();

        Book selectedBook = null;

        for (Book book : books) {
            if (book.getBookID().equalsIgnoreCase(bookID)) {
                selectedBook = book;
                break;
            }
        }

        if (selectedBook == null) {
            System.out.println("Book not found.");
            return;
        }

        System.out.println("\nSelected book: " + selectedBook.getTitle());
        System.out.print("Are you sure you want to delete this book? (Y/N): ");

        String confirmation = scanner.nextLine();

        if (!confirmation.equalsIgnoreCase("Y")) {
            System.out.println("Delete operation cancelled.");
            return;
        }

        bookService.deleteBook(selectedBook.getBookID());

        System.out.println("\nBook deleted successfully.");
    }

    private static void displayBooks(List<Book> books) {

        if (books.isEmpty()) {
            System.out.println("\nNo books found.");
            return;
        }

        try {
            List<Genre> genres = genreService.getAllGenres();

            System.out.println("\n===== Book Catalog =====");

            for (Book book : books) {
                String genreName = "Unknown";

                for (Genre genre : genres) {
                    if (genre.getGenreID().equals(book.getGenreID())) {
                        genreName = genre.getGenreName();
                        break;
                    }
                }

                System.out.println("--------------------------------");
                System.out.println("Book ID: " + book.getBookID());
                System.out.println("Title: " + book.getTitle());
                System.out.println("Author: " + book.getAuthor());
                System.out.println("ISBN: " + book.getISBN());
                System.out.println("Genre: " + genreName);
            }

            System.out.println("--------------------------------");
            System.out.println("Total books found: " + books.size());

        } catch (SQLException e) {
            System.out.println("Error retrieving genres: " + e.getMessage());
        }
    }

    private static void viewAllMembers() throws SQLException {
        List<Member> members = memberService.getAllMembers();
        displayMembers(members);
    }

    private static void searchMembers() throws SQLException {
        System.out.print("\nEnter first name, last name, username, or email: ");
        String searchTerm = scanner.nextLine();

        List<Member> members = memberService.searchMembers(searchTerm);
        displayMembers(members);
    }

    private static void registerMember() throws SQLException {

        System.out.println("\n===== Register Member =====");

        System.out.print("Username: ");
        String userName = scanner.nextLine();

        System.out.print("First name: ");
        String firstName = scanner.nextLine();

        System.out.print("Last name: ");
        String lastName = scanner.nextLine();

        System.out.print("Email: ");
        String email = scanner.nextLine();

        System.out.print("Phone number: ");
        String phoneNumber = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        LibraryUser user = new LibraryUser(
                null,
                userName,
                firstName,
                lastName,
                email,
                phoneNumber,
                password,
                0,
                LocalDate.now(),
                "Active"
        );

        Member member = new Member(
                null,
                null,
                4,
                LocalDate.now(),
                "Active"
        );

        memberService.registerMember(user, member);

        System.out.println("\nMember registered successfully.");
    }

    private static void updateMember() throws SQLException {

        List<Member> members = memberService.getAllMembers();

        if (members.isEmpty()) {
            System.out.println("No members found.");
            return;
        }

        displayMembers(members);

        System.out.print("\nEnter Member ID to update (example: M1): ");
        String memberID = scanner.nextLine().trim().toUpperCase();

        Member member = members.stream()
                .filter(m -> m.getMemberID().equalsIgnoreCase(memberID))
                .findFirst()
                .orElse(null);

        if (member == null) {
            System.out.println("\nMember not found.");
            return;
        }

        LibraryUser user = member.getLibraryUser();

        System.out.println("\n===== Update Member =====");
        System.out.println("Press Enter to keep the current value.");

        System.out.print("First Name (" + user.getFirstName() + "): ");
        String firstName = scanner.nextLine();
        if (!firstName.trim().isEmpty()) {
            user.setFirstName(firstName);
        }

        System.out.print("Last Name (" + user.getLastName() + "): ");
        String lastName = scanner.nextLine();
        if (!lastName.trim().isEmpty()) {
            user.setLastName(lastName);
        }

        System.out.print("Email (" + user.getEmail() + "): ");
        String email = scanner.nextLine();
        if (!email.trim().isEmpty()) {
            user.setEmail(email);
        }

        System.out.print("Phone Number (" + user.getPhoneNumber() + "): ");
        String phoneNumber = scanner.nextLine();
        if (!phoneNumber.trim().isEmpty()) {
            user.setPhoneNumber(phoneNumber);
        }

        System.out.print("Membership Status (" + member.getMembershipStatus()
                + ") [Active/Inactive]: ");
        String status = scanner.nextLine();
        if (!status.trim().isEmpty()) {
            member.setMembershipStatus(status);
        }

        memberService.updateMember(member);

        System.out.println("\nMember updated successfully.");
    }

    private static void deleteMember() throws SQLException {

        List<Member> members = memberService.getAllMembers();

        if (members.isEmpty()) {
            System.out.println("No members found.");
            return;
        }

        displayMembers(members);

        System.out.print("\nEnter Member ID to delete (example: M1): ");
        String memberID = scanner.nextLine().trim().toUpperCase();

        Member member = members.stream()
                .filter(m -> m.getMemberID().equalsIgnoreCase(memberID))
                .findFirst()
                .orElse(null);

        if (member == null) {
            System.out.println("\nMember not found.");
            return;
        }

        LibraryUser user = member.getLibraryUser();

        System.out.println("\nMember: " + user.getFirstName() + " " + user.getLastName());
        System.out.println("Email: " + user.getEmail());

        System.out.print("\nAre you sure you want to delete this member? (Y/N): ");
        String confirmation = scanner.nextLine();

        if (confirmation.equalsIgnoreCase("Y")) {
            memberService.deleteMember(member.getMemberID());
            System.out.println("\nMember deleted successfully.");
        } else {
            System.out.println("\nDeletion cancelled.");
        }
    }

    private static void displayMembers(List<Member> members) {

        if (members.isEmpty()) {
            System.out.println("\nNo members found.");
            return;
        }

        System.out.println("\n===== Member Directory =====");

        for (Member member : members) {

            LibraryUser user = member.getLibraryUser();

            System.out.println("--------------------------------");
            System.out.println("Member ID: " + member.getMemberID());
            System.out.println("User ID: " + user.getUserID());
            System.out.println("Name: " + user.getFirstName() + " " + user.getLastName());
            System.out.println("Username: " + user.getUserName());
            System.out.println("Email: " + user.getEmail());
            System.out.println("Phone: " + user.getPhoneNumber());
            System.out.println("Maximum Books Allowed: " + member.getMaxBooksAllowed());
            System.out.println("Registration Date: " + member.getRegistrationDate());
            System.out.println("Membership Status: " + member.getMembershipStatus());
        }

        System.out.println("--------------------------------");
        System.out.println("Total members found: " + members.size());
    }

    private static void memberLogin() {

        try {
            System.out.print("Username: ");
            String userName = scanner.nextLine();

            System.out.print("Password: ");
            String password = scanner.nextLine();

            LibraryUser user = memberService.loginMember(userName, password);

            if (user == null) {
                System.out.println("Invalid username or password, or account is inactive.");
                return;
            }

            String roleName = libraryUserRepository.getRoleNameByID(user.getRoleID());

            if (!"Member".equalsIgnoreCase(roleName)) {
                System.out.println("This account does not have member access. Please use the appropriate login.");
                return;
            }

            String memberID = memberService.getMemberIDByUserID(user.getUserID());

            if (memberID == null) {
                System.out.println("This account is not registered as a member.");
                return;
            }

            loggedInMemberID = memberID;
            loggedInRole = "Member";

            System.out.println("Welcome, " + user.getFirstName() + "!");
            System.out.println("Member login successful.");

        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Login error: " + e.getMessage());
        }
    }

    private static void memberLogout() {

        if (loggedInMemberID == null) {
            System.out.println("No member is currently logged in.");
            return;
        }

        loggedInMemberID = null;
        loggedInRole = "";

        System.out.println("Member logged out successfully.");
    }

    private static void employeeLogin() {

        try {
            System.out.print("Username: ");
            String userName = scanner.nextLine();

            System.out.print("Password: ");
            String password = scanner.nextLine();

            LibraryUser user = employeeService.loginEmployee(userName, password);

            if (user == null) {
                System.out.println("Invalid username or password, or account is inactive.");
                return;
            }

            String roleName = libraryUserRepository.getRoleNameByID(user.getRoleID());

            if (!"Employee".equalsIgnoreCase(roleName)
                    && !"Admin".equalsIgnoreCase(roleName)) {
                System.out.println("This account does not have employee access.");
                return;
            }

            loggedInRole = roleName;

            if ("Employee".equalsIgnoreCase(roleName)) {
                loggedInEmployeeID =
                        employeeService.getEmployeeIDByUserID(user.getUserID());

                if (loggedInEmployeeID == null) {
                    loggedInRole = "";
                    System.out.println("No employee record was found for this account.");
                    return;
                }
            }

            System.out.println("Welcome, " + user.getFirstName() + "!");
            System.out.println(roleName + " login successful.");

        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Login error: " + e.getMessage());
        }
    }

    private static void employeeLogout() {

        if (loggedInEmployeeID == null && loggedInRole.isEmpty()) {
            System.out.println("No employee is currently logged in.");
            return;
        }

        loggedInEmployeeID = null;
        loggedInRole = "";

        System.out.println("Employee logged out successfully.");
    }

    private static void viewAllEmployees() throws SQLException {
        List<Employee> employees = employeeService.getAllEmployees();
        displayEmployees(employees);
    }

    private static void searchEmployees() throws SQLException {

        System.out.print("\nEnter name, username, email, or position: ");
        String searchTerm = scanner.nextLine();

        List<Employee> employees = employeeService.searchEmployees(searchTerm);
        displayEmployees(employees);
    }

    private static void registerEmployee() throws SQLException {

        System.out.println("\n===== Register Employee =====");

        System.out.print("Username: ");
        String userName = scanner.nextLine();

        System.out.print("First name: ");
        String firstName = scanner.nextLine();

        System.out.print("Last name: ");
        String lastName = scanner.nextLine();

        System.out.print("Email: ");
        String email = scanner.nextLine();

        System.out.print("Phone number: ");
        String phoneNumber = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        System.out.print("Position: ");
        String position = scanner.nextLine();

        LibraryUser user = new LibraryUser(
                null,
                userName,
                firstName,
                lastName,
                email,
                phoneNumber,
                password,
                0,
                LocalDate.now(),
                "Active"
        );

        Employee employee = new Employee(
                null,
                null,
                position,
                LocalDate.now()
        );

        employeeService.registerEmployee(user, employee);

        System.out.println("\nEmployee registered successfully.");
    }

    private static void updateEmployee() throws SQLException {

        List<Employee> employees = employeeService.getAllEmployees();

        if (employees.isEmpty()) {
            System.out.println("No employees found.");
            return;
        }

        displayEmployees(employees);

        System.out.print("\nEnter Employee ID to update (example: E1): ");
        String employeeID = scanner.nextLine().trim().toUpperCase();

        Employee employee = employees.stream()
                .filter(e -> e.getEmployeeID().equalsIgnoreCase(employeeID))
                .findFirst()
                .orElse(null);

        if (employee == null) {
            System.out.println("\nEmployee not found.");
            return;
        }

        LibraryUser user = employee.getLibraryUser();

        System.out.println("\n===== Update Employee =====");
        System.out.println("Press Enter to keep the current value.");

        System.out.print("First Name (" + user.getFirstName() + "): ");
        String firstName = scanner.nextLine();
        if (!firstName.trim().isEmpty()) {
            user.setFirstName(firstName);
        }

        System.out.print("Last Name (" + user.getLastName() + "): ");
        String lastName = scanner.nextLine();
        if (!lastName.trim().isEmpty()) {
            user.setLastName(lastName);
        }

        System.out.print("Email (" + user.getEmail() + "): ");
        String email = scanner.nextLine();
        if (!email.trim().isEmpty()) {
            user.setEmail(email);
        }

        System.out.print("Phone Number (" + user.getPhoneNumber() + "): ");
        String phoneNumber = scanner.nextLine();
        if (!phoneNumber.trim().isEmpty()) {
            user.setPhoneNumber(phoneNumber);
        }

        System.out.print("Position (" + employee.getPosition() + "): ");
        String position = scanner.nextLine();
        if (!position.trim().isEmpty()) {
            employee.setPosition(position);
        }

        System.out.print("Account Status (" + user.getAccountStatus()
                + ") [Active/Inactive]: ");
        String status = scanner.nextLine();
        if (!status.trim().isEmpty()) {
            user.setAccountStatus(status);
        }

        employeeService.updateEmployee(employee);

        System.out.println("\nEmployee updated successfully.");
    }

    private static void deleteEmployee() throws SQLException {

        List<Employee> employees = employeeService.getAllEmployees();

        if (employees.isEmpty()) {
            System.out.println("No employees found.");
            return;
        }

        displayEmployees(employees);

        System.out.print("\nEnter Employee ID to delete (example: E1): ");
        String employeeID = scanner.nextLine().trim().toUpperCase();

        Employee employeeToDelete = null;

        for (Employee employee : employees) {
            if (employee.getEmployeeID().equalsIgnoreCase(employeeID)) {
                employeeToDelete = employee;
                break;
            }
        }

        if (employeeToDelete == null) {
            System.out.println("Employee not found.");
            return;
        }

        System.out.println("Employee: "
                + employeeToDelete.getLibraryUser().getFirstName() + " "
                + employeeToDelete.getLibraryUser().getLastName());

        System.out.print("Are you sure you want to delete this employee? (Y/N): ");
        String confirmation = scanner.nextLine().trim();

        if (confirmation.equalsIgnoreCase("Y")) {
            employeeService.deleteEmployee(employeeToDelete.getEmployeeID());
            System.out.println("Employee deleted successfully.");
        } else {
            System.out.println("Deletion cancelled.");
        }
    }

    private static void displayEmployees(List<Employee> employees) {

        if (employees.isEmpty()) {
            System.out.println("\nNo employees found.");
            return;
        }

        System.out.println("\n===== Employee Directory =====");

        for (Employee employee : employees) {
            LibraryUser user = employee.getLibraryUser();

            System.out.println("--------------------------------");
            System.out.println("Employee ID: " + employee.getEmployeeID());
            System.out.println("User ID: " + user.getUserID());
            System.out.println("Name: " + user.getFirstName() + " " + user.getLastName());
            System.out.println("Username: " + user.getUserName());
            System.out.println("Email: " + user.getEmail());
            System.out.println("Phone: " + user.getPhoneNumber());
            System.out.println("Position: " + employee.getPosition());
            System.out.println("Hire Date: " + employee.getHireDate());
            System.out.println("Account Status: " + user.getAccountStatus());
        }

        System.out.println("--------------------------------");
        System.out.println("Total employees found: " + employees.size());
    }

    private static void viewAllBookCopies() throws SQLException {

        List<BookCopy> bookCopies = bookCopyService.getAllBookCopies();

        if (bookCopies.isEmpty()) {
            System.out.println("No book copies found.");
            System.out.println("Total book copies: 0");
            return;
        }

        System.out.println("\n--- Book Copies ---");

        for (BookCopy copy : bookCopies) {
            System.out.println("Copy ID: " + copy.getBookCopyID()
                    + " | Book ID: " + copy.getBookID()
                    + " | Barcode: " + copy.getBarcode()
                    + " | Status: " + copy.getAvailabilityStatus());
        }

        System.out.println("--------------------------------");
        System.out.println("Total book copies: " + bookCopies.size());
    }

    private static void addBookCopy() throws SQLException {

        System.out.print("Enter Book ID (example: B1): ");
        String bookID = scanner.nextLine().trim().toUpperCase();

        System.out.print("Enter Barcode: ");
        String barcode = scanner.nextLine().trim();

        BookCopy bookCopy = new BookCopy();
        bookCopy.setBookID(bookID);
        bookCopy.setBarcode(barcode);

        bookCopyService.addBookCopy(bookCopy);

        System.out.println("Book copy added successfully.");
    }

    private static void updateBookCopy() throws SQLException {

        System.out.println("\n===== Update Book Copy =====");

        List<BookCopy> bookCopies = bookCopyService.getAllBookCopies();

        if (bookCopies.isEmpty()) {
            System.out.println("No book copies are available to update.");
            return;
        }

        viewAllBookCopies();

        System.out.print("\nEnter Book Copy ID to update (example: BC1): ");
        String bookCopyID = scanner.nextLine().trim().toUpperCase();

        BookCopy selectedCopy = bookCopies.stream()
                .filter(copy -> copy.getBookCopyID().equalsIgnoreCase(bookCopyID))
                .findFirst()
                .orElse(null);

        if (selectedCopy == null) {
            System.out.println("Book copy not found.");
            return;
        }

        System.out.println("\nSelected Book Copy: " + selectedCopy.getBookCopyID());
        System.out.println("Book ID: " + selectedCopy.getBookID());
        System.out.println("Current Barcode: " + selectedCopy.getBarcode());

        System.out.print("Enter new barcode: ");
        String barcode = scanner.nextLine().trim();

        selectedCopy.setBarcode(barcode);

        boolean updated = bookCopyService.updateBookCopy(selectedCopy);

        if (updated) {
            System.out.println("\nBook copy updated successfully.");
        } else {
            System.out.println("\nBook copy could not be updated.");
        }
    }

    private static void deleteBookCopy() throws SQLException {

        System.out.println("\n===== Delete Book Copy =====");

        List<BookCopy> bookCopies = bookCopyService.getAllBookCopies();

        if (bookCopies.isEmpty()) {
            System.out.println("No book copies are available to delete.");
            return;
        }

        viewAllBookCopies();

        System.out.print("\nEnter Book Copy ID to delete (example: BC1): ");
        String bookCopyID = scanner.nextLine().trim().toUpperCase();

        BookCopy selectedCopy = bookCopies.stream()
                .filter(copy -> copy.getBookCopyID().equalsIgnoreCase(bookCopyID))
                .findFirst()
                .orElse(null);

        if (selectedCopy == null) {
            System.out.println("Book copy not found.");
            return;
        }

        System.out.println("\nSelected Book Copy: " + selectedCopy.getBookCopyID());
        System.out.println("Book ID: " + selectedCopy.getBookID());
        System.out.println("Barcode: " + selectedCopy.getBarcode());
        System.out.println("Availability: " + selectedCopy.getAvailabilityStatus());

        System.out.print("\nAre you sure you want to delete this book copy? (Y/N): ");
        String confirmation = scanner.nextLine().trim();

        if (!confirmation.equalsIgnoreCase("Y")) {
            System.out.println("Delete operation cancelled.");
            return;
        }

        boolean deleted = bookCopyService.deleteBookCopy(bookCopyID);

        if (deleted) {
            System.out.println("\nBook copy deleted successfully.");
        } else {
            System.out.println("\nBook copy could not be deleted.");
            System.out.println("It may be checked out or have existing borrowing history.");
        }
    }    

    private static void checkoutBook() throws SQLException {

        System.out.print("Enter Member ID (example: M1): ");
        String memberID = scanner.nextLine().trim().toUpperCase();

        System.out.print("Enter Book Copy ID (example: BC1): ");
        String bookCopyID = scanner.nextLine().trim().toUpperCase();

        String transactionID =
                borrowTransactionService.checkoutBook(bookCopyID, memberID);

        System.out.println("\nBook checked out successfully.");
        System.out.println("Transaction ID: " + transactionID);
        System.out.println("Due Date: " + LocalDate.now().plusDays(21));
    }

    private static void returnBook() throws SQLException {

        System.out.print("Enter Book Copy ID (example: BC1): ");
        String bookCopyID = scanner.nextLine().trim().toUpperCase();

        borrowTransactionService.returnBook(bookCopyID);

        System.out.println("Book returned successfully.");
    }

    private static void renewBook() throws SQLException {

        System.out.print("Enter Book Copy ID (example: BC1): ");
        String bookCopyID = scanner.nextLine().trim().toUpperCase();

        borrowTransactionService.renewBook(bookCopyID);

        System.out.println("Book renewed successfully.");
    }

    private static void viewAllBorrowTransactions() throws SQLException {

        List<BorrowTransaction> transactions =
                borrowTransactionService.getAllBorrowTransactions();

        if (transactions.isEmpty()) {
            System.out.println("No borrowing transactions found.");
            System.out.println("Total borrowing transactions: 0");
            return;
        }

        System.out.println("\n--- Borrowing Transactions ---");

        for (BorrowTransaction transaction : transactions) {
            System.out.println(
                    "Transaction ID: " + transaction.getTransactionID()
                    + " | Book Copy ID: " + transaction.getBookCopyID()
                    + " | Member ID: " + transaction.getMemberID()
                    + " | Borrow Date: " + transaction.getBorrowDate()
                    + " | Due Date: " + transaction.getDueDate()
                    + " | Return Date: " + transaction.getReturnDate()
                    + " | Renewals Used: " + transaction.getRenewalCount()
                    + " | Renewals Remaining: " + transaction.getRenewalsRemaining()
                    + " | Status: " + transaction.getTransactionStatus()
            );
        }

        System.out.println("--------------------------------");
        System.out.println("Total borrowing transactions: " + transactions.size());
    }

    private static void viewMemberBorrowingHistory() {

        try {
            System.out.print("Enter Member ID (example: M1): ");
            String memberID = scanner.nextLine().trim().toUpperCase();

            List<Member> members = memberService.getAllMembers();

            Member selectedMember = null;

            for (Member member : members) {
                if (member.getMemberID().equalsIgnoreCase(memberID)) {
                    selectedMember = member;
                    break;
                }
            }

            if (selectedMember == null) {
                System.out.println("Member not found.");
                return;
            }

            String selectedMemberID = selectedMember.getMemberID();

            List<BorrowTransaction> transactions =
                    borrowTransactionService.getBorrowingHistoryByMember(selectedMemberID);

            if (transactions.isEmpty()) {
                System.out.println("No borrowing history found for this member.");
                System.out.println("Total borrowing transactions: 0");
                return;
            }

            System.out.println("\nMember Borrowing History");
            System.out.println("Outstanding Fine Balance: $"
                    + borrowTransactionService.getOutstandingFineBalance(selectedMemberID));
            System.out.println("------------------------------------------------------------");

            for (BorrowTransaction transaction : transactions) {
                System.out.println("Transaction ID: " + transaction.getTransactionID());
                System.out.println("Book Title: " + transaction.getBookTitle());
                System.out.println("Book Copy ID: " + transaction.getBookCopyID());
                System.out.println("Borrow Date: " + transaction.getBorrowDate());
                System.out.println("Due Date: " + transaction.getDueDate());
                System.out.println("Return Date: "
                        + (transaction.getReturnDate() == null
                                ? "Not Returned"
                                : transaction.getReturnDate()));
                System.out.println("Renewals Used: " + transaction.getRenewalCount());
                System.out.println("Renewals Remaining: " + transaction.getRenewalsRemaining());
                System.out.println("Status: " + transaction.getTransactionStatus());
                System.out.println("Fine ID: " + transaction.getFineID());
                System.out.println("Fine Amount: $" + transaction.getFineAmount());
                System.out.println("Days Overdue: " + transaction.getDaysOverdue());
                System.out.println("Fine Status: " + transaction.getFineStatus());
                System.out.println("------------------------------------------------------------");
            }

            System.out.println("Total borrowing transactions: " + transactions.size());

        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Error retrieving borrowing history: " + e.getMessage());
        }
    }

    private static void viewMyBorrowingHistory() {

        if (loggedInMemberID == null) {
            System.out.println("Please log in to view your borrowing history.");
            return;
        }

        try {
            List<BorrowTransaction> transactions =
                    borrowTransactionService.getBorrowingHistoryByMember(loggedInMemberID);

            System.out.println("\nMy Borrowing History");
            System.out.println("Outstanding Fine Balance: $"
                    + borrowTransactionService.getOutstandingFineBalance(loggedInMemberID));
            System.out.println("------------------------------------------------------------");

            if (transactions.isEmpty()) {
                System.out.println("You have no borrowing history.");
                return;
            }

            for (BorrowTransaction transaction : transactions) {
                System.out.println("Transaction ID: " + transaction.getTransactionID());
                System.out.println("Fine ID: " + transaction.getFineID());
                System.out.println("Book Title: " + transaction.getBookTitle());
                System.out.println("Borrow Date: " + transaction.getBorrowDate());
                System.out.println("Due Date: " + transaction.getDueDate());
                System.out.println("Return Date: "
                        + (transaction.getReturnDate() == null
                                ? "Not Returned"
                                : transaction.getReturnDate()));
                System.out.println("Renewals Used: " + transaction.getRenewalCount());
                System.out.println("Renewals Remaining: " + transaction.getRenewalsRemaining());
                System.out.println("Status: " + transaction.getTransactionStatus());
                System.out.println("Fine Amount: $" + transaction.getFineAmount());
                System.out.println("Days Overdue: " + transaction.getDaysOverdue());
                System.out.println("Fine Status: " + transaction.getFineStatus());
                System.out.println("------------------------------------------------------------");
            }

        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Error retrieving borrowing history: " + e.getMessage());
        }
    }

    private static void recordFinePayment() {

        try {
            System.out.print("Enter Fine ID (example: F1): ");
            String fineID = scanner.nextLine().trim().toUpperCase();

            System.out.print("Confirm that this fine has been paid? (Y/N): ");
            String confirmation = scanner.nextLine().trim();

            if (!confirmation.equalsIgnoreCase("Y")) {
                System.out.println("Payment recording cancelled.");
                return;
            }

            borrowTransactionService.recordFinePayment(fineID);

            System.out.println("Fine payment recorded successfully.");

        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Error recording fine payment: " + e.getMessage());
        }
    }

    private static boolean hasAccess(String choice) {

        switch (choice) {
            case "1":
            case "2":
                return true;

            case "24":
            case "27":
                return loggedInRole.isEmpty();

            case "25":
            case "26":
                return loggedInRole.equals("Member");

            case "3":
            case "4":
            case "5":
            case "6":
            case "7":
            case "8":
            case "9":
            case "10":
            case "16":
            case "17":
            case "18":
            case "19":
            case "20":
            case "21":
            case "22":
            case "23":
            case "29":
            case "30":
                return loggedInRole.equals("Employee")
                        || loggedInRole.equals("Admin");

            case "11":
            case "12":
            case "13":
            case "14":
            case "15":
                return loggedInRole.equals("Admin");

            case "28":
                return loggedInRole.equals("Employee")
                        || loggedInRole.equals("Admin");

            case "0":
                return true;

            default:
                return false;
        }
    }
}
