package com.librarymanagement.web;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Book;
import com.librarymanagement.models.BookCopy;
import com.librarymanagement.models.BorrowTransaction;
import com.librarymanagement.models.Genre;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.models.Member;
import com.librarymanagement.services.BookCopyService;
import com.librarymanagement.services.BookService;
import com.librarymanagement.services.BorrowTransactionService;
import com.librarymanagement.services.GenreService;
import com.librarymanagement.services.MemberService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LibraryWebServer {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final long SESSION_SECONDS = 8 * 60 * 60;

    private static final int MEMBER_ROLE = 1;
    private static final int EMPLOYEE_ROLE = 2;
    private static final int ADMIN_ROLE = 3;

    private record Session(
            String userID,
            String memberID,
            String employeeID,
            int roleID,
            Instant expiresAt
    ) {}

    private LibraryWebServer() {}

    public static void start(int port) throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", port), 0
        );

        server.createContext(
                "/api/admin/dashboard",
                new AdminDashboardHandler(LibraryWebServer::authorizeAdminDashboard)
        );

        server.createContext(
                "/api/admin/members",
                new AdminMembersHandler(LibraryWebServer::authorizeAdminDashboard)
        );

        server.createContext(
                "/api/admin/member-loans",
                new AdminMemberLoansHandler(LibraryWebServer::authorizeAdminDashboard)
        );

        server.createContext("/api/health", LibraryWebServer::health);
        server.createContext("/api/books", LibraryWebServer::books);
        server.createContext("/api/register", LibraryWebServer::register);
        server.createContext("/api/login", LibraryWebServer::login);
        server.createContext("/api/logout", LibraryWebServer::logout);
        server.createContext("/api/me", LibraryWebServer::me);
        server.createContext("/api/borrow", LibraryWebServer::borrow);
        server.createContext("/api/return", LibraryWebServer::returnBook);
        server.createContext("/api/renew", LibraryWebServer::renew);
        server.createContext("/api/my-books", LibraryWebServer::myBooks);

        server.createContext(
                "/api/",
                x -> sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}")
        );

        server.createContext("/", LibraryWebServer::staticFile);

        server.start();

        System.out.println("Library website: http://localhost:" + port + "/catalog.html");
        System.out.println("Database check: http://localhost:" + port + "/api/health");
        System.out.println("Live books API: http://localhost:" + port + "/api/books");
    }

    private static void register(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/register", "POST")) {
            return;
        }

        try {

            JsonObject json = readJson(x);

            String fullName = requiredString(json, "fullName").trim();
            String email = requiredString(json, "email").trim();
            String password = requiredString(json, "password");

            if (fullName.isBlank() || email.isBlank() || password.length() < 8) {
                sendJson(x, 400, "{\"error\":\"Invalid registration information.\"}");
                return;
            }

            String[] names = fullName.split("\\s+", 2);

            if (names.length < 2) {
                sendJson(x, 400, "{\"error\":\"Please enter your first and last name.\"}");
                return;
            }

            LibraryUser user = new LibraryUser();

            user.setFirstName(names[0]);
            user.setLastName(names[1]);
            user.setUserName(email);
            user.setEmail(email);
            user.setPasswordHash(password);

            Member member = new Member();
            member.setMaxBooksAllowed(4);

            new MemberService().registerMember(user, member);

            sendJson(x, 201, "{\"message\":\"Account created successfully!\"}");

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendJson(x, 400, "{\"error\":\"Invalid registration information.\"}");

        } catch (SQLException e) {

            System.err.println("Registration failed: " + e);

            if (isDuplicate(e)) {
                sendJson(
                        x,
                        409,
                        "{\"error\":\"An account with this email or username already exists.\"}"
                );
            } else {
                sendJson(x, 500, "{\"error\":\"Unable to create account.\"}");
            }

        } catch (Exception e) {

            System.err.println("Registration failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to create account.\"}");
        }
    }

    private static void login(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/login", "POST")) {
            return;
        }

        try {

            JsonObject json = readJson(x);

            String username = requiredString(json, "username").trim();
            String password = requiredString(json, "password");

            if (username.isBlank() || password.isBlank()) {
                sendJson(x, 400, "{\"error\":\"Email and password are required.\"}");
                return;
            }

            MemberService service = new MemberService();
            LibraryUser user = service.loginMember(username, password);

            if (user == null) {
                sendJson(x, 401, "{\"error\":\"Invalid email or password.\"}");
                return;
            }

            int roleID = user.getRoleID();

            if (roleID != MEMBER_ROLE &&
                    roleID != EMPLOYEE_ROLE &&
                    roleID != ADMIN_ROLE) {

                sendJson(x, 403, "{\"error\":\"Account role is not supported.\"}");
                return;
            }

            String memberID = null;
            String employeeID = null;

            if (roleID == MEMBER_ROLE) {

                memberID = service.getMemberIDByUserID(user.getUserID());

                if (memberID == null) {
                    sendJson(
                            x,
                            403,
                            "{\"error\":\"This account is not registered as a library member.\"}"
                    );
                    return;
                }

            } else {

                employeeID = activeEmployeeID(user.getUserID());

                if (employeeID == null) {
                    sendJson(
                            x,
                            403,
                            "{\"error\":\"This staff account is not active.\"}"
                    );
                    return;
                }
            }

            String previousToken = sessionToken(x);

            if (previousToken != null) {
                SESSIONS.remove(previousToken);
            }

            byte[] tokenBytes = new byte[32];
            RANDOM.nextBytes(tokenBytes);

            String token = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(tokenBytes);

            SESSIONS.put(
                    token,
                    new Session(
                            user.getUserID(),
                            memberID,
                            employeeID,
                            roleID,
                            Instant.now().plusSeconds(SESSION_SECONDS)
                    )
            );

            x.getResponseHeaders().add(
                    "Set-Cookie",
                    "librarySession=" + token
                            + "; HttpOnly; SameSite=Strict; Path=/; Max-Age="
                            + SESSION_SECONDS
            );

            sendJson(
                    x,
                    200,
                    "{\"message\":\"Login successful.\","
                            + "\"roleID\":" + roleID + ","
                            + "\"role\":" + q(roleName(roleID)) + "}"
            );

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendJson(x, 400, "{\"error\":\"Invalid login information.\"}");

        } catch (SQLException e) {

            System.err.println("Login failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to sign in right now.\"}");

        } catch (Exception e) {

            System.err.println("Login failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to sign in right now.\"}");
        }
    }

    private static String activeEmployeeID(String userID) throws SQLException {

        String sql = "SELECT employeeID FROM Employee "
                + "WHERE userID = ? AND employeeStatus = 'Active'";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, userID);

            try (ResultSet results = statement.executeQuery()) {

                if (results.next()) {
                    return results.getString("employeeID");
                }
            }
        }

        return null;
    }

    private static String roleName(int roleID) {

        return switch (roleID) {
            case MEMBER_ROLE -> "Member";
            case EMPLOYEE_ROLE -> "Employee";
            case ADMIN_ROLE -> "Admin";
            default -> "Unknown";
        };
    }

    private static void logout(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/logout", "POST")) {
            return;
        }

        String token = sessionToken(x);

        if (token != null) {
            SESSIONS.remove(token);
        }

        x.getResponseHeaders().add(
                "Set-Cookie",
                "librarySession=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0"
        );

        sendJson(x, 200, "{\"message\":\"Logged out successfully.\"}");
    }

    private static void me(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/me", "GET")) {
            return;
        }

        Session session = requireSession(x);

        if (session == null) {
            return;
        }

        sendJson(
                x,
                200,
                "{\"memberID\":" + q(session.memberID())
                        + ",\"userID\":" + q(session.userID())
                        + ",\"employeeID\":" + q(session.employeeID())
                        + ",\"roleID\":" + session.roleID()
                        + ",\"role\":" + q(roleName(session.roleID()))
                        + "}"
        );
    }

    private static Session requireSession(HttpExchange x) throws IOException {

        Session session = currentSession(x);

        if (session == null) {
            sendJson(
                    x,
                    401,
                    "{\"error\":\"Please sign in to continue.\"}"
            );
        }

        return session;
    }

    private static Session requireMember(HttpExchange x) throws IOException {

        Session session = requireSession(x);

        if (session == null) {
            return null;
        }

        if (session.roleID() != MEMBER_ROLE || session.memberID() == null) {

            sendJson(
                    x,
                    403,
                    "{\"error\":\"This action requires a member account.\"}"
            );

            return null;
        }

        return session;
    }

    private static Session requireStaff(HttpExchange x) throws IOException {

        Session session = requireSession(x);

        if (session == null) {
            return null;
        }

        if (session.roleID() != EMPLOYEE_ROLE &&
                session.roleID() != ADMIN_ROLE) {

            sendJson(
                    x,
                    403,
                    "{\"error\":\"Staff access is required.\"}"
            );

            return null;
        }

        return session;
    }

    private static boolean authorizeAdminDashboard(HttpExchange x)
            throws IOException {

        return requireAdmin(x) != null;
    }

    private static Session requireAdmin(HttpExchange x) throws IOException {

        Session session = requireSession(x);

        if (session == null) {
            return null;
        }

        if (session.roleID() != ADMIN_ROLE) {

            sendJson(
                    x,
                    403,
                    "{\"error\":\"Administrator access is required.\"}"
            );

            return null;
        }

        return session;
    }

    private static Session currentSession(HttpExchange x) {

        String token = sessionToken(x);

        if (token == null) {
            return null;
        }

        Session session = SESSIONS.get(token);

        if (session == null) {
            return null;
        }

        if (Instant.now().isAfter(session.expiresAt())) {
            SESSIONS.remove(token);
            return null;
        }

        return session;
    }

    private static String sessionToken(HttpExchange x) {

        String cookies = x.getRequestHeaders().getFirst("Cookie");

        if (cookies == null) {
            return null;
        }

        for (String cookie : cookies.split(";")) {

            String trimmed = cookie.trim();

            if (trimmed.startsWith("librarySession=")) {
                return trimmed.substring("librarySession=".length());
            }
        }

        return null;
    }

    private static void borrow(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/borrow", "POST")) {
            return;
        }

        Session session = requireMember(x);

        if (session == null) {
            return;
        }

        try {

            JsonObject json = readJson(x);
            String bookID = requiredString(json, "bookID").trim();

            if (bookID.isBlank()) {
                sendJson(x, 400, "{\"error\":\"Book ID is required.\"}");
                return;
            }

            String copyID = null;

            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT TOP 1 bookCopyID FROM BookCopy "
                                 + "WHERE bookID = ? AND availabilityStatus = 'Available' "
                                 + "ORDER BY bookCopyID"
                 )) {

                statement.setString(1, bookID);

                try (ResultSet results = statement.executeQuery()) {
                    if (results.next()) {
                        copyID = results.getString("bookCopyID");
                    }
                }
            }

            if (copyID == null) {
                sendJson(x, 409, "{\"error\":\"No available copies of this book.\"}");
                return;
            }

            String transactionID = new BorrowTransactionService()
                    .checkoutBook(copyID, session.memberID());

            sendJson(
                    x,
                    201,
                    "{\"message\":\"Book borrowed successfully.\","
                            + "\"transactionID\":" + q(transactionID) + "}"
            );

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendJson(x, 400, "{\"error\":" + q(e.getMessage()) + "}");

        } catch (SQLException e) {

            System.err.println("Borrow failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to borrow book.\"}");
        }
    }

    private static void returnBook(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/return", "POST")) {
            return;
        }

        Session session = requireMember(x);

        if (session == null) {
            return;
        }

        try {

            String bookCopyID = requiredString(
                    readJson(x),
                    "bookCopyID"
            ).trim();

            if (!ownsActiveLoan(session.memberID(), bookCopyID)) {
                sendJson(
                        x,
                        403,
                        "{\"error\":\"You do not have an active loan for this book.\"}"
                );
                return;
            }

            new BorrowTransactionService().returnBook(bookCopyID);

            sendJson(x, 200, "{\"message\":\"Book returned successfully.\"}");

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendJson(x, 400, "{\"error\":" + q(e.getMessage()) + "}");

        } catch (SQLException e) {

            System.err.println("Return failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to return book.\"}");
        }
    }

    private static void renew(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/renew", "POST")) {
            return;
        }

        Session session = requireMember(x);

        if (session == null) {
            return;
        }

        try {

            String bookCopyID = requiredString(
                    readJson(x),
                    "bookCopyID"
            ).trim();

            if (!ownsActiveLoan(session.memberID(), bookCopyID)) {
                sendJson(
                        x,
                        403,
                        "{\"error\":\"You do not have an active loan for this book.\"}"
                );
                return;
            }

            new BorrowTransactionService().renewBook(bookCopyID);

            sendJson(x, 200, "{\"message\":\"Book renewed successfully.\"}");

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendJson(x, 400, "{\"error\":" + q(e.getMessage()) + "}");

        } catch (SQLException e) {

            System.err.println("Renewal failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to renew book.\"}");
        }
    }

    private static void myBooks(HttpExchange x) throws IOException {

        if (!requireMethod(x, "/api/my-books", "GET")) {
            return;
        }

        Session session = requireMember(x);

        if (session == null) {
            return;
        }

        try {

            List<BorrowTransaction> transactions =
                    new BorrowTransactionService()
                            .getBorrowingHistoryByMember(session.memberID());

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            for (BorrowTransaction transaction : transactions) {

                if (!first) {
                    json.append(',');
                }

                first = false;

                json.append('{')
                        .append("\"transactionID\":")
                        .append(q(transaction.getTransactionID())).append(',')
                        .append("\"bookCopyID\":")
                        .append(q(transaction.getBookCopyID())).append(',')
                        .append("\"title\":")
                        .append(q(transaction.getBookTitle())).append(',')
                        .append("\"borrowedDate\":")
                        .append(q(transaction.getBorrowDate().toString())).append(',')
                        .append("\"dueDate\":")
                        .append(q(transaction.getDueDate().toString())).append(',')
                        .append("\"returnedDate\":")
                        .append(transaction.getReturnDate() == null
                                ? "null"
                                : q(transaction.getReturnDate().toString()))
                        .append(',')
                        .append("\"status\":")
                        .append(q(transaction.getTransactionStatus())).append(',')
                        .append("\"renewalsRemaining\":")
                        .append(transaction.getRenewalsRemaining()).append(',')
                        .append("\"fineAmount\":")
                        .append(transaction.getFineAmount() == null
                                ? "0"
                                : transaction.getFineAmount())
                        .append('}');
            }

            sendJson(x, 200, json.append(']').toString());

        } catch (SQLException e) {

            System.err.println("Borrowing history failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to load borrowing history.\"}");
        }
    }

    private static boolean ownsActiveLoan(String memberID, String bookCopyID)
            throws SQLException {

        if (bookCopyID == null || bookCopyID.isBlank()) {
            return false;
        }

        String sql = "SELECT COUNT(*) FROM BorrowTransaction "
                + "WHERE memberID = ? AND bookCopyID = ? AND returnDate IS NULL";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, memberID);
            statement.setString(2, bookCopyID);

            try (ResultSet results = statement.executeQuery()) {
                return results.next() && results.getInt(1) > 0;
            }
        }
    }

    private static JsonObject readJson(HttpExchange x) throws IOException {

        String body = new String(
                x.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );

        return JsonParser.parseString(body).getAsJsonObject();
    }

    private static String requiredString(JsonObject json, String key) {

        if (!json.has(key) || json.get(key).isJsonNull()) {
            throw new IllegalArgumentException("Missing field: " + key);
        }

        return json.get(key).getAsString();
    }

    private static boolean requireMethod(
            HttpExchange x,
            String path,
            String method
    ) throws IOException {

        if (!path.equals(x.getRequestURI().getPath())) {
            sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}");
            return false;
        }

        if (!method.equals(x.getRequestMethod())) {

            x.getResponseHeaders().set("Allow", method);

            sendJson(
                    x,
                    405,
                    "{\"error\":" + q(method + " only") + "}"
            );

            return false;
        }

        return true;
    }

    private static boolean isDuplicate(SQLException e) {
        return e.getErrorCode() == 2601 || e.getErrorCode() == 2627;
    }

    private static void health(HttpExchange x) throws IOException {

        if (!allowGet(x)) {
            return;
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            sendJson(
                    x,
                    200,
                    "{\"status\":\"ok\",\"database\":\"connected\"}"
            );

        } catch (Exception e) {

            System.err.println("SQL Server health check failed: " + e);

            sendJson(
                    x,
                    503,
                    "{\"status\":\"error\",\"database\":\"unavailable\"}"
            );
        }
    }

    private static void books(HttpExchange x) throws IOException {

        if (!"/api/books".equals(x.getRequestURI().getPath())) {
            sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}");
            return;
        }

        if ("POST".equals(x.getRequestMethod())) {

            if (requireStaff(x) == null) {
                return;
            }

            addBook(x);
            return;
        }

        if ("PUT".equals(x.getRequestMethod())) {

            if (requireStaff(x) == null) {
                return;
            }

            updateBook(x);
            return;
        }

        if ("DELETE".equals(x.getRequestMethod())) {

            if (requireStaff(x) == null) {
                return;
            }

            deleteBook(x);
            return;
        }

        if (!allowGet(x)) {
            return;
        }

        try {

            List<Book> books = new BookService().getAllBooks();
            List<Genre> genres = new GenreService().getAllGenres();
            List<BookCopy> copies = new BookCopyService().getAllBookCopies();

            Map<String, String> genreNames = new HashMap<>();

            for (Genre genre : genres) {
                genreNames.put(
                        genre.getGenreID(),
                        genre.getGenreName()
                );
            }

            Map<String, Integer> total = new HashMap<>();
            Map<String, Integer> available = new HashMap<>();

            for (BookCopy copy : copies) {

                total.merge(
                        copy.getBookID(),
                        1,
                        Integer::sum
                );

                if ("Available".equalsIgnoreCase(copy.getAvailabilityStatus())) {
                    available.merge(
                            copy.getBookID(),
                            1,
                            Integer::sum
                    );
                }
            }

            StringBuilder json = new StringBuilder("[");
            boolean first = true;

            for (Book book : books) {

                if (!first) {
                    json.append(',');
                }

                first = false;

                String id = book.getBookID();
                int availableCount = available.getOrDefault(id, 0);

                json.append('{')
                        .append("\"id\":").append(q(id)).append(',')
                        .append("\"title\":").append(q(book.getTitle())).append(',')
                        .append("\"author\":").append(q(book.getAuthor())).append(',')
                        .append("\"isbn\":").append(q(book.getISBN())).append(',')
                        .append("\"genre\":").append(q(
                                genreNames.getOrDefault(book.getGenreID(), "Unknown")
                        )).append(',')
                        .append("\"category\":").append(q(
                                genreNames.getOrDefault(book.getGenreID(), "Unknown")
                        )).append(',')
                        .append("\"genreID\":").append(q(book.getGenreID())).append(',')
                        .append("\"copies\":").append(total.getOrDefault(id, 0)).append(',')
                        .append("\"availableCopies\":").append(availableCount).append(',')
                        .append("\"available\":").append(availableCount > 0)
                        .append('}');
            }

            sendJson(x, 200, json.append(']').toString());

        } catch (Exception e) {

            System.err.println("Could not load books: " + e);

            sendJson(
                    x,
                    503,
                    "{\"error\":\"Cannot load books from database\"}"
            );
        }
    }

    private static void addBook(HttpExchange x) throws IOException {

        try {

            JsonObject json = readJson(x);

            String title = requiredString(json, "title").trim();
            String author = requiredString(json, "author").trim();
            String isbn = requiredString(json, "isbn").trim();
            String genreID = requiredString(json, "genreID").trim();
            int copies = json.get("copies").getAsInt();

            if (title.isBlank() ||
                    author.isBlank() ||
                    isbn.isBlank() ||
                    genreID.isBlank() ||
                    copies < 0 ||
                    copies > 1000) {

                sendJson(
                        x,
                        400,
                        "{\"error\":\"Invalid book information.\"}"
                );

                return;
            }

            try (Connection connection = DatabaseConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {

                    String bookID;

                    String insertBook =
                            "INSERT INTO Book (title, author, ISBN, genreID) " +
                                    "OUTPUT INSERTED.bookID VALUES (?, ?, ?, ?)";

                    try (PreparedStatement statement =
                                 connection.prepareStatement(insertBook)) {

                        statement.setString(1, title);
                        statement.setString(2, author);
                        statement.setString(3, isbn);
                        statement.setString(4, genreID);

                        try (ResultSet result = statement.executeQuery()) {

                            if (!result.next()) {
                                throw new SQLException("Book was not created.");
                            }

                            bookID = result.getString(1);
                        }
                    }

                    String insertCopy =
                            "INSERT INTO BookCopy (bookID, barcode, availabilityStatus) " +
                                    "VALUES (?, ?, 'Available')";

                    try (PreparedStatement statement =
                                 connection.prepareStatement(insertCopy)) {

                        for (int i = 0; i < copies; i++) {

                            statement.setString(1, bookID);
                            statement.setString(
                                    2,
                                    "LIB-" + UUID.randomUUID()
                            );

                            statement.addBatch();
                        }

                        if (copies > 0) {
                            statement.executeBatch();
                        }
                    }

                    connection.commit();

                    sendJson(
                            x,
                            201,
                            "{\"message\":\"Book added successfully.\",\"id\":"
                                    + q(bookID) + "}"
                    );

                } catch (Exception e) {

                    connection.rollback();
                    throw e;
                }
            }

        } catch (SQLException e) {

            System.err.println("Add book failed: " + e);

            if (isDuplicate(e)) {
                sendJson(
                        x,
                        409,
                        "{\"error\":\"A book with this ISBN already exists.\"}"
                );
            } else {
                sendJson(x, 500, "{\"error\":\"Unable to add book.\"}");
            }

        } catch (Exception e) {

            System.err.println("Add book failed: " + e);
            sendJson(x, 400, "{\"error\":\"Invalid book information.\"}");
        }
    }

    private static void updateBook(HttpExchange x) throws IOException {

        try {

            JsonObject json = readJson(x);

            String bookID = requiredString(json, "id").trim();
            String title = requiredString(json, "title").trim();
            String author = requiredString(json, "author").trim();
            String isbn = requiredString(json, "isbn").trim();
            String genreID = requiredString(json, "genreID").trim();

            if (bookID.isBlank() ||
                    title.isBlank() ||
                    author.isBlank() ||
                    isbn.isBlank() ||
                    genreID.isBlank()) {

                sendJson(
                        x,
                        400,
                        "{\"error\":\"Please complete all fields.\"}"
                );

                return;
            }

            Book book = new Book();

            book.setBookID(bookID);
            book.setTitle(title);
            book.setAuthor(author);
            book.setISBN(isbn);
            book.setGenreID(genreID);

            new BookService().updateBook(book);

            sendJson(x, 200, "{\"message\":\"Book updated successfully.\"}");

        } catch (SQLException e) {

            System.err.println("Update book failed: " + e);

            if (isDuplicate(e)) {
                sendJson(x, 409, "{\"error\":\"This ISBN is already in use.\"}");
            } else {
                sendJson(x, 500, "{\"error\":\"Unable to update book.\"}");
            }

        } catch (Exception e) {

            System.err.println("Update book failed: " + e);
            sendJson(x, 400, "{\"error\":\"Invalid book information.\"}");
        }
    }

    private static void deleteBook(HttpExchange x) throws IOException {

        try {

            JsonObject json = readJson(x);
            String bookID = requiredString(json, "id").trim();

            if (bookID.isBlank()) {
                sendJson(x, 400, "{\"error\":\"Book ID is required.\"}");
                return;
            }

            try (Connection connection = DatabaseConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {

                    String check =
                            "SELECT COUNT(*) FROM BookCopy bc "
                                    + "WHERE bc.bookID = ? AND ("
                                    + "bc.availabilityStatus <> 'Available' OR "
                                    + "EXISTS (SELECT 1 FROM BorrowTransaction bt "
                                    + "WHERE bt.bookCopyID = bc.bookCopyID))";

                    try (PreparedStatement statement =
                                 connection.prepareStatement(check)) {

                        statement.setString(1, bookID);

                        try (ResultSet result = statement.executeQuery()) {

                            result.next();

                            if (result.getInt(1) > 0) {

                                connection.rollback();

                                sendJson(
                                        x,
                                        409,
                                        "{\"error\":\"This book has borrowing history or unavailable copies and cannot be deleted.\"}"
                                );

                                return;
                            }
                        }
                    }

                    try (PreparedStatement statement =
                                 connection.prepareStatement(
                                         "DELETE FROM BookCopy WHERE bookID = ?"
                                 )) {

                        statement.setString(1, bookID);
                        statement.executeUpdate();
                    }

                    try (PreparedStatement statement =
                                 connection.prepareStatement(
                                         "DELETE FROM Book WHERE bookID = ?"
                                 )) {

                        statement.setString(1, bookID);

                        if (statement.executeUpdate() == 0) {

                            connection.rollback();

                            sendJson(x, 404, "{\"error\":\"Book not found.\"}");
                            return;
                        }
                    }

                    connection.commit();

                    sendJson(x, 200, "{\"message\":\"Book deleted successfully.\"}");

                } catch (SQLException e) {

                    connection.rollback();
                    throw e;
                }
            }

        } catch (SQLException e) {

            System.err.println("Delete book failed: " + e);
            sendJson(x, 500, "{\"error\":\"Unable to delete book.\"}");

        } catch (Exception e) {

            System.err.println("Delete book failed: " + e);
            sendJson(x, 400, "{\"error\":\"Invalid book information.\"}");
        }
    }

    private static void staticFile(HttpExchange x) throws IOException {

        if (!allowGet(x)) {
            return;
        }

        String path = x.getRequestURI().getPath();

        if (path.equals("/")) {
            path = "/index.html";
        }

        if (path.contains("..") || !path.matches("/[a-zA-Z0-9_./-]+")) {
            sendPlain(x, 400, "Invalid path");
            return;
        }

        String contentType;

        if (path.endsWith(".html")) {
            contentType = "text/html; charset=utf-8";
        } else if (path.endsWith(".css")) {
            contentType = "text/css; charset=utf-8";
        } else if (path.endsWith(".js")) {
            contentType = "application/javascript; charset=utf-8";
        } else if (path.endsWith(".png")) {
            contentType = "image/png";
        } else if (path.endsWith(".svg")) {
            contentType = "image/svg+xml";
        } else if (path.endsWith(".ico")) {
            contentType = "image/x-icon";
        } else {
            sendPlain(x, 404, "Not found");
            return;
        }

        try (InputStream resource =
                     LibraryWebServer.class.getResourceAsStream("/public" + path)) {

            if (resource == null) {
                sendPlain(x, 404, "Not found");
                return;
            }

            send(x, 200, contentType, resource.readAllBytes());
        }
    }

    private static boolean allowGet(HttpExchange x) throws IOException {

        if ("GET".equals(x.getRequestMethod())) {
            return true;
        }

        x.getResponseHeaders().set("Allow", "GET");
        sendPlain(x, 405, "GET only");

        return false;
    }

    private static String q(String value) {

        if (value == null) {
            return "null";
        }

        StringBuilder out = new StringBuilder("\"");

        for (int i = 0; i < value.length(); i++) {

            char c = value.charAt(i);

            switch (c) {

                case '"':
                    out.append("\\\"");
                    break;

                case '\\':
                    out.append("\\\\");
                    break;

                case '\n':
                    out.append("\\n");
                    break;

                case '\r':
                    out.append("\\r");
                    break;

                case '\t':
                    out.append("\\t");
                    break;

                default:

                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }

        return out.append('"').toString();
    }

    private static void sendJson(
            HttpExchange x,
            int code,
            String body
    ) throws IOException {

        send(
                x,
                code,
                "application/json; charset=utf-8",
                body.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static void sendPlain(
            HttpExchange x,
            int code,
            String body
    ) throws IOException {

        send(
                x,
                code,
                "text/plain; charset=utf-8",
                body.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static void send(
            HttpExchange x,
            int code,
            String type,
            byte[] body
    ) throws IOException {

        x.getResponseHeaders().set("Content-Type", type);
        x.getResponseHeaders().set("Cache-Control", "no-store");

        x.sendResponseHeaders(code, body.length);

        try (var output = x.getResponseBody()) {
            output.write(body);
        }
    }
}