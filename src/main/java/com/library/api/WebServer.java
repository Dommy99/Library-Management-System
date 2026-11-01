package com.library.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class WebServer {
    private WebServer() {}

    public static void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/health", exchange -> {
            if (!exchange.getRequestMethod().equals("GET")) { respond(exchange, 405, "text/plain", "Method Not Allowed".getBytes(StandardCharsets.UTF_8)); return; }
            respond(exchange, 200, "application/json", "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
        });
        server.createContext("/", WebServer::serveStatic);
        server.start();
        System.out.println("Library Management System: http://localhost:" + port);
    }

    private static void serveStatic(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) { respond(exchange, 405, "text/plain", new byte[0]); return; }
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        if (!path.equals("/index.html") && !path.equals("/css/styles.css") && !path.equals("/js/app.js")) {
            respond(exchange, 404, "text/plain", "Not Found".getBytes(StandardCharsets.UTF_8)); return;
        }
        String contentType = path.endsWith(".css") ? "text/css; charset=utf-8" : path.endsWith(".js") ? "text/javascript; charset=utf-8" : "text/html; charset=utf-8";
        try (InputStream stream = WebServer.class.getResourceAsStream("/public" + path)) {
            if (stream == null) { respond(exchange, 404, "text/plain", new byte[0]); return; }
            respond(exchange, 200, contentType, stream.readAllBytes());
        }
    }

    private static void respond(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        try (var output = exchange.getResponseBody()) { output.write(body); }
    }
}
