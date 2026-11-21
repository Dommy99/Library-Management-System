package com.librarymanagement.web;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Book;
import com.librarymanagement.models.BookCopy;
import com.librarymanagement.models.Genre;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.models.Member;
import com.librarymanagement.services.BookService;
import com.librarymanagement.services.BookCopyService;
import com.librarymanagement.services.GenreService;
import com.librarymanagement.services.MemberService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LibraryWebServer {

    private LibraryWebServer() {}

    public static void start(int port) throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", port), 0
        );

        server.createContext("/api/health", LibraryWebServer::health);
        server.createContext("/api/books", LibraryWebServer::books);
        server.createContext("/api/register", LibraryWebServer::register);
        server.createContext("/api/login", LibraryWebServer::login);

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

        if (!"/api/register".equals(x.getRequestURI().getPath())) {
            sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}");
            return;
        }

        if (!"POST".equals(x.getRequestMethod())) {
            x.getResponseHeaders().set("Allow", "POST");
            sendJson(x, 405, "{\"error\":\"POST only\"}");
            return;
        }

        try {

            String body = new String(
                    x.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            JsonObject json = JsonParser.parseString(body).getAsJsonObject();

            String fullName = json.get("fullName").getAsString().trim();
            String email = json.get("email").getAsString().trim();
            String password = json.get("password").getAsString();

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
            member.setMaxBooksAllowed(5);

            new MemberService().registerMember(user, member);

            sendJson(x, 201, "{\"message\":\"Account created successfully!\"}");

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendJson(x, 400, "{\"error\":\"Invalid registration information.\"}");

        } catch (SQLException e) {

            System.err.println("Registration failed: " + e);

            if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {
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

        if (!"/api/login".equals(x.getRequestURI().getPath())) {
            sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}");
            return;
        }

        if (!"POST".equals(x.getRequestMethod())) {
            x.getResponseHeaders().set("Allow", "POST");
            sendJson(x, 405, "{\"error\":\"POST only\"}");
            return;
        }

        try {

            String body = new String(
                    x.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            JsonObject json = JsonParser.parseString(body).getAsJsonObject();

            String username = json.get("username").getAsString().trim();
            String password = json.get("password").getAsString();

            if (username.isBlank() || password.isBlank()) {
                sendJson(x, 400, "{\"error\":\"Email and password are required.\"}");
                return;
            }

            LibraryUser user = new MemberService().loginMember(
                    username,
                    password
            );

            if (user == null) {
                sendJson(x, 401, "{\"error\":\"Invalid email or password.\"}");
                return;
            }

            sendJson(x, 200, "{\"message\":\"Login successful.\"}");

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
            addBook(x);
            return;
        }

        if ("PUT".equals(x.getRequestMethod())) {
            updateBook(x);
            return;
        }

        if ("DELETE".equals(x.getRequestMethod())) {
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

            String body = new String(
                    x.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            JsonObject json = JsonParser.parseString(body).getAsJsonObject();

            String title = json.get("title").getAsString().trim();
            String author = json.get("author").getAsString().trim();
            String isbn = json.get("isbn").getAsString().trim();
            String genreID = json.get("genreID").getAsString().trim();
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
                            "{\"message\":\"Book added successfully.\",\"id\":" +
                                    q(bookID) + "}"
                    );

                } catch (Exception e) {

                    connection.rollback();
                    throw e;
                }
            }

        } catch (SQLException e) {

            System.err.println("Add book failed: " + e);

            if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {

                sendJson(
                        x,
                        409,
                        "{\"error\":\"A book with this ISBN already exists.\"}"
                );

            } else {

                sendJson(
                        x,
                        500,
                        "{\"error\":\"Unable to add book.\"}"
                );
            }

        } catch (Exception e) {

            System.err.println("Add book failed: " + e);

            sendJson(
                    x,
                    400,
                    "{\"error\":\"Invalid book information.\"}"
            );
        }
    }

    private static void updateBook(HttpExchange x) throws IOException {

        try {

            String body = new String(
                    x.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            JsonObject json = JsonParser.parseString(body).getAsJsonObject();

            String bookID = json.get("id").getAsString().trim();
            String title = json.get("title").getAsString().trim();
            String author = json.get("author").getAsString().trim();
            String isbn = json.get("isbn").getAsString().trim();
            String genreID = json.get("genreID").getAsString().trim();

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

            sendJson(
                    x,
                    200,
                    "{\"message\":\"Book updated successfully.\"}"
            );

        } catch (SQLException e) {

            System.err.println("Update book failed: " + e);

            if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {

                sendJson(
                        x,
                        409,
                        "{\"error\":\"This ISBN is already in use.\"}"
                );

            } else {

                sendJson(
                        x,
                        500,
                        "{\"error\":\"Unable to update book.\"}"
                );
            }

        } catch (Exception e) {

            System.err.println("Update book failed: " + e);

            sendJson(
                    x,
                    400,
                    "{\"error\":\"Invalid book information.\"}"
            );
        }
    }

    private static void deleteBook(HttpExchange x) throws IOException {

        try {

            String body = new String(
                    x.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            String bookID = json.get("id").getAsString().trim();

            if (bookID.isBlank()) {
                sendJson(x, 400, "{\"error\":\"Book ID is required.\"}");
                return;
            }

            try (Connection connection = DatabaseConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {

                    String check =
                            "SELECT COUNT(*) FROM BookCopy bc " +
                                    "WHERE bc.bookID = ? AND (" +
                                    "bc.availabilityStatus <> 'Available' OR " +
                                    "EXISTS (SELECT 1 FROM BorrowTransaction bt " +
                                    "WHERE bt.bookCopyID = bc.bookCopyID))";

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

                    String deleteCopies =
                            "DELETE FROM BookCopy WHERE bookID = ?";

                    try (PreparedStatement statement =
                                 connection.prepareStatement(deleteCopies)) {

                        statement.setString(1, bookID);
                        statement.executeUpdate();
                    }

                    String deleteBook =
                            "DELETE FROM Book WHERE bookID = ?";

                    try (PreparedStatement statement =
                                 connection.prepareStatement(deleteBook)) {

                        statement.setString(1, bookID);

                        if (statement.executeUpdate() == 0) {

                            connection.rollback();

                            sendJson(
                                    x,
                                    404,
                                    "{\"error\":\"Book not found.\"}"
                            );

                            return;
                        }
                    }

                    connection.commit();

                    sendJson(
                            x,
                            200,
                            "{\"message\":\"Book deleted successfully.\"}"
                    );

                } catch (SQLException e) {

                    connection.rollback();
                    throw e;
                }
            }

        } catch (SQLException e) {

            System.err.println("Delete book failed: " + e);

            sendJson(
                    x,
                    500,
                    "{\"error\":\"Unable to delete book.\"}"
            );

        } catch (Exception e) {

            System.err.println("Delete book failed: " + e);

            sendJson(
                    x,
                    400,
                    "{\"error\":\"Invalid book information.\"}"
            );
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

            send(
                    x,
                    200,
                    contentType,
                    resource.readAllBytes()
            );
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