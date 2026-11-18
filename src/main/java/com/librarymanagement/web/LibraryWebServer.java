package com.librarymanagement.web;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Book;
import com.librarymanagement.models.BookCopy;
import com.librarymanagement.models.Genre;
import com.librarymanagement.services.BookService;
import com.librarymanagement.services.BookCopyService;
import com.librarymanagement.services.GenreService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * LOCAL-ONLY integration proof-of-concept.
 * Does not expose write routes or personal member data until authentication
 * and authorization are implemented.
 */
public final class LibraryWebServer {
    private LibraryWebServer() {}

    public static void start(int port) throws IOException {
        // Important: bound to loopback to avoid exposing unauthenticated pages on the network.
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/health", LibraryWebServer::health);
        server.createContext("/api/books", LibraryWebServer::books);
        server.createContext("/api/", x -> sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}"));
        server.createContext("/", LibraryWebServer::staticFile);
        server.start();
        System.out.println("Library website: http://localhost:" + port + "/catalog.html");
        System.out.println("Database check: http://localhost:" + port + "/api/health");
        System.out.println("Live books API: http://localhost:" + port + "/api/books");
    }

    private static void health(HttpExchange x) throws IOException {
        if (!allowGet(x)) return;
        try (var ignored = DatabaseConnection.getConnection()) {
            sendJson(x, 200, "{\"status\":\"ok\",\"database\":\"connected\"}");
        } catch (Exception e) {
            System.err.println("SQL Server health check failed: " + e);
            sendJson(x, 503, "{\"status\":\"error\",\"database\":\"unavailable\"}");
        }
    }

    private static void books(HttpExchange x) throws IOException {
        if (!allowGet(x)) return;
        if (!"/api/books".equals(x.getRequestURI().getPath())) {
            sendJson(x, 404, "{\"error\":\"Unknown endpoint\"}");
            return;
        }
        try {
            List<Book> books = new BookService().getAllBooks();
            List<Genre> genres = new GenreService().getAllGenres();
            List<BookCopy> copies = new BookCopyService().getAllBookCopies();

            Map<String,String> genreNames = new HashMap<>();
            for (Genre g: genres) genreNames.put(g.getGenreID(), g.getGenreName());
            Map<String,Integer> total = new HashMap<>();
            Map<String,Integer> available = new HashMap<>();
            for (BookCopy c: copies) {
                total.merge(c.getBookID(), 1, Integer::sum);
                if ("Available".equalsIgnoreCase(c.getAvailabilityStatus())) {
                    available.merge(c.getBookID(), 1, Integer::sum);
                }
            }

            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            for (Book b: books) {
                if (!first) json.append(',');
                first = false;
                String id = b.getBookID();
                int availableCount = available.getOrDefault(id, 0);
                json.append('{')
                    .append("\"id\":").append(q(id)).append(',')
                    .append("\"title\":").append(q(b.getTitle())).append(',')
                    .append("\"author\":").append(q(b.getAuthor())).append(',')
                    .append("\"isbn\":").append(q(b.getISBN())).append(',')
                    .append("\"genre\":").append(q(genreNames.getOrDefault(b.getGenreID(), "Unknown"))).append(',')
                    .append("\"category\":").append(q(genreNames.getOrDefault(b.getGenreID(), "Unknown"))).append(',')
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
        else { sendPlain(x, 404, "Not found"); return; }

        try (InputStream resource = LibraryWebServer.class.getResourceAsStream("/public" + path)) {
            if (resource == null) { sendPlain(x, 404, "Not found"); return; }
            send(x, 200, contentType, resource.readAllBytes());
        }
    }

    private static boolean allowGet(HttpExchange x) throws IOException {
        if ("GET".equals(x.getRequestMethod())) return true;
        x.getResponseHeaders().set("Allow", "GET");
        sendPlain(x, 405, "GET only");
        return false;
    }

    /** Escape strings for valid JSON; does not leak database objects directly. */
    private static String q(String value) {
        if (value == null) return "null";
        StringBuilder out = new StringBuilder("\"");
        for (int i=0; i<value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int)c));
                    else out.append(c);
            }
        }
        return out.append('"').toString();
    }

    private static void sendJson(HttpExchange x, int code, String body) throws IOException {
        send(x, code, "application/json; charset=utf-8", body.getBytes(StandardCharsets.UTF_8));
    }
    private static void sendPlain(HttpExchange x, int code, String body) throws IOException {
        send(x, code, "text/plain; charset=utf-8", body.getBytes(StandardCharsets.UTF_8));
    }
    private static void send(HttpExchange x, int code, String type, byte[] body) throws IOException {
        x.getResponseHeaders().set("Content-Type", type);
        x.getResponseHeaders().set("Cache-Control", "no-store");
        x.sendResponseHeaders(code, body.length);
        try (var output = x.getResponseBody()) { output.write(body); }
    }
}
