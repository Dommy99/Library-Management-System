package com.librarymanagement.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.librarymanagement.database.DatabaseConnection;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class AdminDashboardHandler implements HttpHandler {

    private static final String STATISTICS_SQL = """
            SELECT
                (SELECT COUNT(*) FROM Book) AS totalBooks,
                (SELECT COUNT(*) FROM Member) AS totalMembers,
                (SELECT COUNT(*) FROM BorrowTransaction
                 WHERE returnDate IS NULL) AS activeLoans,
                (SELECT COUNT(*) FROM BorrowTransaction
                 WHERE returnDate IS NULL
                 AND dueDate < CAST(GETDATE() AS date)) AS overdueBooks
            """;

    private static final String ACTIVITY_SQL = """
            SELECT TOP 10
                u.firstName,
                u.lastName,
                b.title,
                bt.borrowDate,
                bt.returnDate
            FROM BorrowTransaction bt
            JOIN BookCopy bc ON bt.bookCopyID = bc.bookCopyID
            JOIN Book b ON bc.bookID = b.bookID
            JOIN Member m ON bt.memberID = m.memberID
            JOIN LibraryUser u ON m.userID = u.userID
            ORDER BY bt.borrowDate DESC
            """;

    private static final String OVERDUE_SQL = """
            SELECT
                u.firstName,
                u.lastName,
                b.title,
                bt.dueDate,
                DATEDIFF(
                    day,
                    bt.dueDate,
                    CAST(GETDATE() AS date)
                ) AS daysOverdue
            FROM BorrowTransaction bt
            JOIN BookCopy bc ON bt.bookCopyID = bc.bookCopyID
            JOIN Book b ON bc.bookID = b.bookID
            JOIN Member m ON bt.memberID = m.memberID
            JOIN LibraryUser u ON m.userID = u.userID
            WHERE bt.returnDate IS NULL
              AND bt.dueDate < CAST(GETDATE() AS date)
            ORDER BY bt.dueDate ASC
            """;

    @FunctionalInterface
    public interface AdminAuthorizer {
        boolean authorize(HttpExchange exchange) throws IOException;
    }

    private final AdminAuthorizer authorizer;

    public AdminDashboardHandler(AdminAuthorizer authorizer) {
        this.authorizer = authorizer;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        if (!"/api/admin/dashboard".equals(
                exchange.getRequestURI().getPath())) {

            send(exchange, 404, "{\"error\":\"Not found\"}");
            return;
        }

        if (!"GET".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET");
            send(exchange, 405, "{\"error\":\"GET only\"}");
            return;
        }

        if (!authorizer.authorize(exchange)) {
            return;
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            JsonObject dashboard = new JsonObject();

            loadStatistics(connection, dashboard);
            dashboard.add("recentActivity", loadActivity(connection));
            dashboard.add("overdueLoans", loadOverdue(connection));

            send(exchange, 200, dashboard.toString());

        } catch (SQLException e) {

            System.err.println("Admin dashboard failed: " + e);

            send(
                    exchange,
                    500,
                    "{\"error\":\"Unable to load dashboard information.\"}"
            );
        }
    }

    private void loadStatistics(
            Connection connection,
            JsonObject dashboard
    ) throws SQLException {

        try (PreparedStatement statement =
                     connection.prepareStatement(STATISTICS_SQL);
             ResultSet results = statement.executeQuery()) {

            if (results.next()) {

                dashboard.addProperty(
                        "totalBooks",
                        results.getInt("totalBooks")
                );

                dashboard.addProperty(
                        "totalMembers",
                        results.getInt("totalMembers")
                );

                dashboard.addProperty(
                        "activeLoans",
                        results.getInt("activeLoans")
                );

                dashboard.addProperty(
                        "overdueBooks",
                        results.getInt("overdueBooks")
                );
            }
        }
    }

    private JsonArray loadActivity(Connection connection)
            throws SQLException {

        JsonArray activities = new JsonArray();

        try (PreparedStatement statement =
                     connection.prepareStatement(ACTIVITY_SQL);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {

                String member = results.getString("firstName")
                        + " " + results.getString("lastName");

                JsonObject borrowed = new JsonObject();

                borrowed.addProperty("member", member);
                borrowed.addProperty(
                        "title",
                        results.getString("title")
                );
                borrowed.addProperty("action", "Borrowed");
                borrowed.addProperty(
                        "date",
                        results.getDate("borrowDate").toString()
                );

                activities.add(borrowed);

                if (results.getDate("returnDate") != null) {

                    JsonObject returned = new JsonObject();

                    returned.addProperty("member", member);
                    returned.addProperty(
                            "title",
                            results.getString("title")
                    );
                    returned.addProperty("action", "Returned");
                    returned.addProperty(
                            "date",
                            results.getDate("returnDate").toString()
                    );

                    activities.add(returned);
                }
            }
        }

        return activities;
    }

    private JsonArray loadOverdue(Connection connection)
            throws SQLException {

        JsonArray overdue = new JsonArray();

        try (PreparedStatement statement =
                     connection.prepareStatement(OVERDUE_SQL);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {

                JsonObject loan = new JsonObject();

                loan.addProperty(
                        "member",
                        results.getString("firstName")
                                + " " + results.getString("lastName")
                );

                loan.addProperty(
                        "title",
                        results.getString("title")
                );

                loan.addProperty(
                        "dueDate",
                        results.getDate("dueDate").toString()
                );

                loan.addProperty(
                        "daysOverdue",
                        results.getInt("daysOverdue")
                );

                overdue.add(loan);
            }
        }

        return overdue;
    }

    private static void send(
            HttpExchange exchange,
            int status,
            String body
    ) throws IOException {

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=utf-8"
        );

        exchange.getResponseHeaders().set("Cache-Control", "no-store");

        exchange.sendResponseHeaders(status, bytes.length);

        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}