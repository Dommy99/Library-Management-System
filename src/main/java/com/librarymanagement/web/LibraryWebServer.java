package com.librarymanagement.web;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Book;
import com.librarymanagement.models.BookCopy;
import com.librarymanagement.models.Genre;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.repositories.LibraryUserRepository;
import com.librarymanagement.services.PasswordService;
import com.librarymanagement.services.BookService;
import com.librarymanagement.services.BookCopyService;
import com.librarymanagement.services.GenreService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Local development server with SQL Server-backed LibraryUser authentication.
 * Username and bcrypt password hashes come from Jai's existing account schema.
 * Roles are looked up by name; Members cannot modify inventory.
 */
public final class LibraryWebServer {
    private static final String COOKIE_NAME = "library_session";
    private static final Duration SESSION_LIFETIME = Duration.ofHours(4);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, WebSession> SESSIONS = new ConcurrentHashMap<>();
    private static final int MAX_LOGIN_ATTEMPTS = 8;
    private static final Duration LOGIN_WINDOW = Duration.ofMinutes(5);
    private static final Map<String, LoginAttempt> LOGIN_ATTEMPTS = new ConcurrentHashMap<>();

    private record WebSession(String userID, String role, Instant expiresAt) {}
    private record LoginAttempt(int count, Instant windowStart) {}

    private LibraryWebServer() {}

    public static void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/health", LibraryWebServer::health);
        server.createContext("/api/books", LibraryWebServer::books);
        server.createContext("/api/genres", LibraryWebServer::genres);
        server.createContext("/api/auth/login", LibraryWebServer::authLogin);
        server.createContext("/api/auth/status", LibraryWebServer::authStatus);
        server.createContext("/api/auth/me", LibraryWebServer::authMe);
        server.createContext("/api/auth/logout", LibraryWebServer::authLogout);
        server.createContext("/api/", x -> sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}"));
        server.createContext("/", LibraryWebServer::staticFile);
        server.start();

        System.out.println("Library website: http://localhost:" + port + "/catalog.html");
        System.out.println("Manage books: http://localhost:" + port + "/manage-books.html");
        System.out.println("Database check: http://localhost:" + port + "/api/health");
        System.out.println("Log in with an Active LibraryUser account from SQL Server.");
    }

    private static void health(HttpExchange x) throws IOException {
        if (!exactPath(x, "/api/health") || !allowGet(x)) return;
        try (var ignored = DatabaseConnection.getConnection()) {
            sendJson(x, 200, "{\"status\":\"ok\",\"database\":\"connected\"}");
        } catch (Exception e) {
            System.err.println("SQL Server health check failed: " + e);
            sendJson(x, 503, "{\"status\":\"error\",\"database\":\"unavailable\"}");
        }
    }

    private static void books(HttpExchange x) throws IOException {
        if (!exactPath(x, "/api/books")) return;
        if ("GET".equals(x.getRequestMethod())) {
            listBooks(x);
        } else if ("POST".equals(x.getRequestMethod())) {
            addBook(x);
        } else if ("PUT".equals(x.getRequestMethod())) {
            updateBook(x);
        } else if ("DELETE".equals(x.getRequestMethod())) {
            deleteBook(x);
        } else {
            x.getResponseHeaders().set("Allow", "GET, POST, PUT, DELETE");
            sendJson(x, 405, "{\"error\":\"Method not allowed\"}");
        }
    }

    private static void listBooks(HttpExchange x) throws IOException {
        try {
            List<Book> books = new BookService().getAllBooks();
            List<Genre> genres = new GenreService().getAllGenres();
            List<BookCopy> copies = new BookCopyService().getAllBookCopies();

            Map<String, String> genreNames = new HashMap<>();
            for (Genre g : genres) genreNames.put(g.getGenreID(), g.getGenreName());
            Map<String, Integer> total = new HashMap<>();
            Map<String, Integer> available = new HashMap<>();
            for (BookCopy c : copies) {
                total.merge(c.getBookID(), 1, Integer::sum);
                if ("Available".equalsIgnoreCase(c.getAvailabilityStatus())) {
                    available.merge(c.getBookID(), 1, Integer::sum);
                }
            }

            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            for (Book b : books) {
                if (!first) json.append(',');
                first = false;
                String id = b.getBookID();
                int availableCount = available.getOrDefault(id, 0);
                String genre = genreNames.getOrDefault(b.getGenreID(), "Unknown");
                json.append('{')
                        .append("\"id\":").append(q(id)).append(',')
                        .append("\"title\":").append(q(b.getTitle())).append(',')
                        .append("\"author\":").append(q(b.getAuthor())).append(',')
                        .append("\"isbn\":").append(q(b.getISBN())).append(',')
                        .append("\"genre\":").append(q(genre)).append(',')
                        .append("\"category\":").append(q(genre)).append(',')
                        .append("\"genreID\":").append(q(b.getGenreID())).append(',')
                        .append("\"copies\":").append(total.getOrDefault(id, 0)).append(',')
                        .append("\"availableCopies\":").append(availableCount).append(',')
                        .append("\"available\":").append(availableCount > 0)
                        .append('}');
            }
            sendJson(x, 200, json.append(']').toString());
        } catch (Exception e) {
            System.err.println("Could not load books: " + e);
            sendJson(x, 503, "{\"error\":\"Cannot load books from database\"}");
        }
    }

    private static void genres(HttpExchange x) throws IOException {
        if (!exactPath(x, "/api/genres") || !allowGet(x)) return;
        try {
            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            for (Genre g : new GenreService().getAllGenres()) {
                if (!first) json.append(',');
                first = false;
                json.append("{\"id\":").append(q(g.getGenreID()))
                        .append(",\"name\":").append(q(g.getGenreName())).append('}');
            }
            sendJson(x, 200, json.append(']').toString());
        } catch (Exception e) {
            System.err.println("Could not load genres: " + e);
            sendJson(x, 503, "{\"error\":\"Cannot load genres\"}");
        }
    }

    private static void addBook(HttpExchange x) throws IOException {
        if (!sameOrigin(x)) {
            sendJson(x, 403, "{\"error\":\"Invalid request origin\"}");
            return;
        }
        if (!inventoryAuthorized(x)) return;
        try {
            Map<String, String> form = readForm(x);
            String title = form.getOrDefault("title", "").trim();
            String author = form.getOrDefault("author", "").trim();
            String isbn = form.getOrDefault("isbn", "").trim();
            String genreID = form.getOrDefault("genreID", "").trim();
            int copies = Integer.parseInt(form.getOrDefault("copies", "-1"));

            Book book = new Book(null, title, author, isbn, genreID);
            String bookID = new BookService().addBookWithCopies(book, copies);
            sendJson(x, 201, "{\"id\":" + q(bookID) + ",\"message\":\"Book added\"}");
        } catch (IllegalArgumentException e) {
            sendJson(x, 400, "{\"error\":" + q(e.getMessage()) + "}");
        } catch (SQLException e) {
            System.err.println("Could not add book: " + e);
            if ("23505".equals(e.getSQLState()) || e.getErrorCode() == 2627
                    || e.getErrorCode() == 2601) {
                sendJson(x, 409, "{\"error\":\"This ISBN or barcode already exists\"}");
            } else if (e.getErrorCode() == 547) {
                sendJson(x, 400, "{\"error\":\"Invalid genre or database relationship\"}");
            } else {
                sendJson(x, 500, "{\"error\":\"Unable to add book\"}");
            }
        }
    }

    private static void updateBook(HttpExchange x) throws IOException {
        if (!sameOrigin(x)) {
            sendJson(x, 403, "{\"error\":\"Invalid request origin\"}");
            return;
        }
        if (!inventoryAuthorized(x)) return;
        try {
            Map<String, String> form = readForm(x);
            String bookID = form.getOrDefault("id", "").trim();
            String title = form.getOrDefault("title", "").trim();
            String author = form.getOrDefault("author", "").trim();
            String isbn = form.getOrDefault("isbn", "").trim();
            String genreID = form.getOrDefault("genreID", "").trim();
            int copies = Integer.parseInt(form.getOrDefault("copies", "-1"));

            Book book = new Book(bookID, title, author, isbn, genreID);
            new BookService().updateBookWithCopies(book, copies);
            sendJson(x, 200, "{\"id\":" + q(bookID) + ",\"message\":\"Book updated\"}");
        } catch (IllegalArgumentException e) {
            sendJson(x, 400, "{\"error\":" + q(e.getMessage()) + "}");
        } catch (SQLException e) {
            System.err.println("Could not update book: " + e);
            if ("02000".equals(e.getSQLState())) {
                sendJson(x, 404, "{\"error\":\"Book not found\"}");
            } else if ("45000".equals(e.getSQLState())) {
                sendJson(x, 409, "{\"error\":" + q(e.getMessage()) + "}");
            } else if ("23505".equals(e.getSQLState()) || e.getErrorCode() == 2627
                    || e.getErrorCode() == 2601) {
                sendJson(x, 409, "{\"error\":\"This ISBN already belongs to another book\"}");
            } else if (e.getErrorCode() == 547) {
                sendJson(x, 400, "{\"error\":\"Invalid genre or database relationship\"}");
            } else {
                sendJson(x, 500, "{\"error\":\"Unable to update book\"}");
            }
        }
    }

    private static void deleteBook(HttpExchange x) throws IOException {
        if (!sameOrigin(x)) {
            sendJson(x, 403, "{\"error\":\"Invalid request origin\"}");
            return;
        }
        if (!inventoryAuthorized(x)) return;
        try {
            Map<String, String> form = readForm(x);
            String bookID = form.getOrDefault("id", "").trim();
            new BookService().deleteBook(bookID);
            sendJson(x, 200, "{\"id\":" + q(bookID) + ",\"message\":\"Book deleted\"}");
        } catch (IllegalArgumentException e) {
            sendJson(x, 400, "{\"error\":" + q(e.getMessage()) + "}");
        } catch (SQLException e) {
            System.err.println("Could not delete book: " + e);
            if ("02000".equals(e.getSQLState())) {
                sendJson(x, 404, "{\"error\":\"Book not found\"}");
            } else if ("45000".equals(e.getSQLState()) || e.getErrorCode() == 547) {
                sendJson(x, 409,
                        "{\"error\":\"Cannot delete this book because copies are "
                        + "unavailable, borrowed, or referenced by library records\"}");
            } else {
                sendJson(x, 500, "{\"error\":\"Unable to delete book\"}");
            }
        }
    }

    /** Login uses the same LibraryUser, Role and bcrypt logic as Main.java. */
    private static void authLogin(HttpExchange x) throws IOException {
        if (!exactPath(x, "/api/auth/login") || !allowPost(x)) return;
        if (!sameOrigin(x)) {
            sendJson(x, 403, "{\"error\":\"Invalid request origin\"}");
            return;
        }

        String client = x.getRemoteAddress().getAddress().getHostAddress();
        LoginAttempt attempts = LOGIN_ATTEMPTS.get(client);
        if (attempts != null && Instant.now().isBefore(attempts.windowStart().plus(LOGIN_WINDOW))
                && attempts.count() >= MAX_LOGIN_ATTEMPTS) {
            sendJson(x, 429, "{\"error\":\"Too many login attempts. Try again later.\"}");
            return;
        }
        try {
            Map<String, String> form = readForm(x);
            String username = form.getOrDefault("username", "").trim();
            String password = form.getOrDefault("password", "");
            if (username.isEmpty() || username.length() > 100 || password.isEmpty() || password.length() > 1024) {
                sendJson(x, 400, "{\"error\":\"Username and password are required\"}");
                return;
            }

            LibraryUserRepository repository = new LibraryUserRepository();
            LibraryUser user = repository.getLibraryUserByUsername(username);
            String role = user == null ? null : repository.getRoleNameByID(user.getRoleID());
            boolean correct = user != null && "Active".equalsIgnoreCase(user.getAccountStatus())
                    && ("Member".equalsIgnoreCase(role) || "Employee".equalsIgnoreCase(role)
                    || "Admin".equalsIgnoreCase(role))
                    && activeRoleRecord(user.getUserID(), role)
                    && passwordValid(password, user.getPasswordHash());
            if (!correct) {
                noteLoginFailure(client);
                sendJson(x, 401, "{\"error\":\"Invalid username or password, or account is inactive\"}");
                return;
            }
            LOGIN_ATTEMPTS.remove(client);
            String previous = sessionToken(x);
            if (previous != null) SESSIONS.remove(previous);
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            SESSIONS.put(token, new WebSession(user.getUserID(), role, Instant.now().plus(SESSION_LIFETIME)));
            x.getResponseHeaders().add("Set-Cookie",
                    COOKIE_NAME + "=" + token + "; Path=/api/; HttpOnly; SameSite=Strict");
            sendJson(x, 200, "{\"authenticated\":true,\"role\":" + q(role)
                    + ",\"username\":" + q(user.getUserName()) + "}");
        } catch (IllegalArgumentException e) {
            sendJson(x, 400, "{\"error\":\"Invalid login request\"}");
        } catch (SQLException e) {
            System.err.println("Login database error: " + e);
            sendJson(x, 503, "{\"error\":\"Account database unavailable\"}");
        }
    }

    private static boolean passwordValid(String password, String hash) {
        try {
            return new PasswordService().verifyPassword(password, hash);
        } catch (IllegalArgumentException e) {
            return false; // malformed hash: fail closed
        }
    }

    private static void noteLoginFailure(String client) {
        LOGIN_ATTEMPTS.compute(client, (key, old) -> {
            Instant now = Instant.now();
            if (old == null || !now.isBefore(old.windowStart().plus(LOGIN_WINDOW))) {
                return new LoginAttempt(1, now);
            }
            return new LoginAttempt(old.count() + 1, old.windowStart());
        });
    }

    /** Enforce both LibraryUser status and membership/employee status. */
    private static boolean activeRoleRecord(String userID, String role) throws SQLException {
        if ("Admin".equalsIgnoreCase(role)) return true;
        String table;
        String status;
        if ("Member".equalsIgnoreCase(role)) {
            table = "dbo.Member";
            status = "membershipStatus";
        } else if ("Employee".equalsIgnoreCase(role)) {
            table = "dbo.Employee";
            status = "employeeStatus";
        } else return false;
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE userID = ? AND " + status + " = 'Active'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, userID);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() && results.getInt(1) > 0;
            }
        }
    }

    /** Verify a session against the database so deactivated accounts immediately lose access. */
    private static WebSession currentSession(HttpExchange x) throws SQLException {
        String token = sessionToken(x);
        if (token == null) return null;
        WebSession session = SESSIONS.get(token);
        if (session == null) return null;
        if (!Instant.now().isBefore(session.expiresAt())) {
            SESSIONS.remove(token);
            return null;
        }
        LibraryUserRepository repository = new LibraryUserRepository();
        LibraryUser user = repository.getLibraryUserByID(session.userID());
        if (user == null || !"Active".equalsIgnoreCase(user.getAccountStatus())
                || !session.role().equalsIgnoreCase(repository.getRoleNameByID(user.getRoleID()))
                || !activeRoleRecord(user.getUserID(), session.role())) {
            SESSIONS.remove(token);
            return null;
        }
        return session;
    }

    private static boolean inventoryAuthorized(HttpExchange x) throws IOException {
        try {
            WebSession session = currentSession(x);
            if (session == null) {
                sendJson(x, 401, "{\"error\":\"Sign in required\"}");
                return false;
            }
            if (!"Employee".equalsIgnoreCase(session.role()) && !"Admin".equalsIgnoreCase(session.role())) {
                sendJson(x, 403, "{\"error\":\"Employee or Admin access required\"}");
                return false;
            }
            return true;
        } catch (SQLException e) {
            System.err.println("Authorization database error: " + e);
            sendJson(x, 503, "{\"error\":\"Cannot verify permissions\"}");
            return false;
        }
    }

    private static void authStatus(HttpExchange x) throws IOException {
        if (!exactPath(x, "/api/auth/status") || !allowGet(x)) return;
        try {
            WebSession session = currentSession(x);
            if (session == null) {
                sendJson(x, 200, "{\"authenticated\":false,\"role\":\"Guest\",\"canManageBooks\":false}");
                return;
            }
            LibraryUser user = new LibraryUserRepository().getLibraryUserByID(session.userID());
            boolean staff = "Employee".equalsIgnoreCase(session.role()) || "Admin".equalsIgnoreCase(session.role());
            sendJson(x, 200, "{\"authenticated\":true,\"role\":" + q(session.role())
                    + ",\"username\":" + q(user.getUserName())
                    + ",\"canManageBooks\":" + staff + "}");
        } catch (SQLException e) {
            System.err.println("Status database error: " + e);
            sendJson(x, 503, "{\"error\":\"Cannot verify session\"}");
        }
    }

    private static void authMe(HttpExchange x) throws IOException {
        if (!exactPath(x, "/api/auth/me") || !allowGet(x)) return;
        try {
            WebSession session = currentSession(x);
            if (session == null) {
                sendJson(x, 401, "{\"error\":\"Sign in required\"}");
                return;
            }
            LibraryUser user = new LibraryUserRepository().getLibraryUserByID(session.userID());
            StringBuilder json = new StringBuilder("{\"username\":").append(q(user.getUserName()))
                    .append(",\"firstName\":").append(q(user.getFirstName()))
                    .append(",\"lastName\":").append(q(user.getLastName()))
                    .append(",\"email\":").append(q(user.getEmail()))
                    .append(",\"phone\":").append(q(user.getPhoneNumber()))
                    .append(",\"role\":").append(q(session.role()));
            if ("Member".equalsIgnoreCase(session.role())) {
                String sql = "SELECT memberID, registrationDate, membershipStatus FROM dbo.Member WHERE userID = ?";
                try (Connection connection = DatabaseConnection.getConnection();
                     PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, user.getUserID());
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) {
                            java.sql.Date registrationDate = result.getDate("registrationDate");
                            json.append(",\"memberID\":").append(q(result.getString("memberID")))
                                    .append(",\"memberSince\":").append(q(registrationDate == null ? null : registrationDate.toString()))
                                    .append(",\"membershipStatus\":").append(q(result.getString("membershipStatus")));
                        }
                    }
                }
            }
            sendJson(x, 200, json.append('}').toString());
        } catch (SQLException e) {
            System.err.println("Profile database error: " + e);
            sendJson(x, 503, "{\"error\":\"Cannot load account\"}");
        }
    }

    private static void authLogout(HttpExchange x) throws IOException {
        if (!exactPath(x, "/api/auth/logout") || !allowPost(x)) return;
        if (!sameOrigin(x)) {
            sendJson(x, 403, "{\"error\":\"Invalid request origin\"}");
            return;
        }
        String token = sessionToken(x);
        if (token != null) SESSIONS.remove(token);
        x.getResponseHeaders().add("Set-Cookie",
                COOKIE_NAME + "=; Path=/api/; HttpOnly; SameSite=Strict; Max-Age=0");
        sendJson(x, 200, "{\"authenticated\":false}");
    }

    private static String sessionToken(HttpExchange x) {
        List<String> headers = x.getRequestHeaders().get("Cookie");
        if (headers == null) return null;
        for (String header : headers) {
            for (String part : header.split(";")) {
                String entry = part.trim();
                if (entry.startsWith(COOKIE_NAME + "=")) {
                    return entry.substring((COOKIE_NAME + "=").length());
                }
            }
        }
        return null;
    }

    private static boolean sameOrigin(HttpExchange x) {
        String origin = x.getRequestHeaders().getFirst("Origin");
        int port = x.getLocalAddress().getPort();
        return ("http://localhost:" + port).equals(origin)
                || ("http://127.0.0.1:" + port).equals(origin);
    }

    /** Form-encoded requests only; avoid adding an unreviewed JSON parser. */
    private static Map<String, String> readForm(HttpExchange x) throws IOException {
        String type = x.getRequestHeaders().getFirst("Content-Type");
        if (type == null || !type.toLowerCase().startsWith("application/x-www-form-urlencoded")) {
            throw new IllegalArgumentException("Expected a form-encoded request.");
        }
        byte[] raw = x.getRequestBody().readNBytes(16_385);
        if (raw.length > 16_384) {
            throw new IllegalArgumentException("Form is too large.");
        }
        String body = new String(raw, StandardCharsets.UTF_8);
        Map<String, String> fields = new HashMap<>();
        if (body.isEmpty()) return fields;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length == 2
                    ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            if (fields.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Duplicate form field.");
            }
        }
        return fields;
    }

    private static void staticFile(HttpExchange x) throws IOException {
        if (!allowGet(x)) return;
        String path = x.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        if (path.contains("..") || !path.matches("/[a-zA-Z0-9_./-]+")) {
            sendPlain(x, 400, "Invalid path");
            return;
        }
        String contentType;
        if (path.endsWith(".html")) contentType = "text/html; charset=utf-8";
        else if (path.endsWith(".css")) contentType = "text/css; charset=utf-8";
        else if (path.endsWith(".js")) contentType = "application/javascript; charset=utf-8";
        else if (path.endsWith(".png")) contentType = "image/png";
        else if (path.endsWith(".svg")) contentType = "image/svg+xml";
        else if (path.endsWith(".ico")) contentType = "image/x-icon";
        else {
            sendPlain(x, 404, "Not found");
            return;
        }
        try (InputStream resource = LibraryWebServer.class.getResourceAsStream("/public" + path)) {
            if (resource == null) {
                sendPlain(x, 404, "Not found");
                return;
            }
            send(x, 200, contentType, resource.readAllBytes());
        }
    }

    private static boolean exactPath(HttpExchange x, String expected) throws IOException {
        if (expected.equals(x.getRequestURI().getPath())) return true;
        sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}");
        return false;
    }

    private static boolean allowGet(HttpExchange x) throws IOException {
        if ("GET".equals(x.getRequestMethod())) return true;
        x.getResponseHeaders().set("Allow", "GET");
        sendPlain(x, 405, "GET only");
        return false;
    }

    private static boolean allowPost(HttpExchange x) throws IOException {
        if ("POST".equals(x.getRequestMethod())) return true;
        x.getResponseHeaders().set("Allow", "POST");
        sendJson(x, 405, "{\"error\":\"POST only\"}");
        return false;
    }

    private static String q(String value) {
        if (value == null) return "null";
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        return out.append('"').toString();
    }

    private static void sendJson(HttpExchange x, int status, String body) throws IOException {
        send(x, status, "application/json; charset=utf-8", body.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendPlain(HttpExchange x, int status, String body) throws IOException {
        send(x, status, "text/plain; charset=utf-8", body.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange x, int status, String type, byte[] body) throws IOException {
        x.getResponseHeaders().set("Content-Type", type);
        x.getResponseHeaders().set("Cache-Control", "no-store");
        x.sendResponseHeaders(status, body.length);
        try (var output = x.getResponseBody()) {
            output.write(body);
        }
    }
}
