package com.librarymanagement.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.librarymanagement.database.DatabaseConnection;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public final class AdminMemberLoansHandler implements HttpHandler {

    @FunctionalInterface
    public interface AdminAuthorizer {
        boolean authorize(HttpExchange exchange) throws IOException;
    }

    private final AdminAuthorizer authorizer;

    public AdminMemberLoansHandler(AdminAuthorizer authorizer) {
        this.authorizer = authorizer;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        if (!"/api/admin/member-loans".equals(
                exchange.getRequestURI().getPath())) {

            sendError(exchange, 404, "Endpoint not found.");
            return;
        }

        if (!authorizer.authorize(exchange)) {
            return;
        }

        if (!"GET".equals(exchange.getRequestMethod())) {

            exchange.getResponseHeaders().set("Allow", "GET");

            sendError(exchange, 405, "Method not allowed.");
            return;
        }

        String memberID = getQueryParameter(
                exchange.getRequestURI().getRawQuery(),
                "memberID"
        );

        if (memberID == null || memberID.isBlank()) {

            sendError(exchange, 400, "Member ID is required.");
            return;
        }

        loadMemberLoans(exchange, memberID);
    }

    private void loadMemberLoans(
            HttpExchange exchange,
            String memberID
    ) throws IOException {

        try (Connection connection = DatabaseConnection.getConnection()) {

            JsonObject member = findMember(connection, memberID);

            if (member == null) {

                sendError(exchange, 404, "Member not found.");
                return;
            }

            JsonArray loans = getLoans(connection, memberID);

            JsonObject response = new JsonObject();

            response.add("member", member);
            response.add("loans", loans);

            response.addProperty("totalLoans", loans.size());

            int activeLoans = 0;
            int overdueLoans = 0;
            int returnedLoans = 0;

            for (int i = 0; i < loans.size(); i++) {

                JsonObject loan = loans.get(i).getAsJsonObject();

                String status = loan.get("status").getAsString();

                switch (status) {

                    case "Borrowed" -> activeLoans++;

                    case "Overdue" -> {
                        activeLoans++;
                        overdueLoans++;
                    }

                    case "Returned" -> returnedLoans++;
                }
            }

            response.addProperty("activeLoans", activeLoans);
            response.addProperty("overdueLoans", overdueLoans);
            response.addProperty("returnedLoans", returnedLoans);

            send(exchange, 200, response);

        } catch (SQLException e) {

            System.err.println(
                    "Unable to load member borrowing history: " + e
            );

            sendError(
                    exchange,
                    500,
                    "Unable to load borrowing history."
            );
        }
    }

    private JsonObject findMember(
            Connection connection,
            String memberID
    ) throws SQLException {

        String sql = """
                SELECT
                    m.memberID,
                    u.firstName,
                    u.lastName,
                    u.email,
                    m.membershipStatus
                FROM Member m
                JOIN LibraryUser u
                    ON m.userID = u.userID
                WHERE m.memberID = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, memberID);

            try (ResultSet results = statement.executeQuery()) {

                if (!results.next()) {
                    return null;
                }

                JsonObject member = new JsonObject();

                member.addProperty(
                        "id",
                        results.getString("memberID")
                );

                member.addProperty(
                        "name",
                        results.getString("firstName") + " " +
                                results.getString("lastName")
                );

                member.addProperty(
                        "email",
                        results.getString("email")
                );

                member.addProperty(
                        "status",
                        results.getString("membershipStatus")
                );

                return member;
            }
        }
    }

    private JsonArray getLoans(
            Connection connection,
            String memberID
    ) throws SQLException {

        String sql = """
                SELECT
                    bt.transactionID,
                    bt.bookCopyID,
                    b.title,
                    b.author,
                    bt.borrowDate,
                    bt.dueDate,
                    bt.returnDate,
                    bt.renewalCount,
                    bt.transactionStatus
                FROM BorrowTransaction bt
                JOIN BookCopy bc
                    ON bt.bookCopyID = bc.bookCopyID
                JOIN Book b
                    ON bc.bookID = b.bookID
                WHERE bt.memberID = ?
                ORDER BY
                    bt.borrowDate DESC,
                    bt.transactionID DESC
                """;

        JsonArray loans = new JsonArray();

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, memberID);

            try (ResultSet results = statement.executeQuery()) {

                while (results.next()) {

                    JsonObject loan = new JsonObject();

                    loan.addProperty(
                            "transactionID",
                            results.getString("transactionID")
                    );

                    loan.addProperty(
                            "bookCopyID",
                            results.getString("bookCopyID")
                    );

                    loan.addProperty(
                            "title",
                            results.getString("title")
                    );

                    loan.addProperty(
                            "author",
                            results.getString("author")
                    );

                    Date borrowDate =
                            results.getDate("borrowDate");

                    Date dueDate =
                            results.getDate("dueDate");

                    Date returnDate =
                            results.getDate("returnDate");

                    loan.addProperty(
                            "borrowDate",
                            borrowDate == null
                                    ? null
                                    : borrowDate.toString()
                    );

                    loan.addProperty(
                            "dueDate",
                            dueDate == null
                                    ? null
                                    : dueDate.toString()
                    );

                    loan.addProperty(
                            "returnDate",
                            returnDate == null
                                    ? null
                                    : returnDate.toString()
                    );

                    loan.addProperty(
                            "renewalCount",
                            results.getInt("renewalCount")
                    );

                    String status;

                    if (returnDate != null) {

                        status = "Returned";

                    } else if (
                            dueDate != null &&
                                    dueDate.toLocalDate().isBefore(LocalDate.now())
                    ) {

                        status = "Overdue";

                    } else {

                        status = "Borrowed";
                    }

                    loan.addProperty("status", status);

                    loans.add(loan);
                }
            }
        }

        return loans;
    }

    private static String getQueryParameter(
            String query,
            String key
    ) {

        if (query == null || query.isBlank()) {
            return null;
        }

        for (String parameter : query.split("&")) {

            String[] parts = parameter.split("=", 2);

            if (parts.length == 2 && parts[0].equals(key)) {

                try {
                    return java.net.URLDecoder.decode(
                            parts[1],
                            StandardCharsets.UTF_8
                    );

                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
        }

        return null;
    }

    private static void sendError(
            HttpExchange exchange,
            int status,
            String message
    ) throws IOException {

        JsonObject response = new JsonObject();

        response.addProperty("error", message);

        send(exchange, status, response);
    }

    private static void send(
            HttpExchange exchange,
            int status,
            JsonObject response
    ) throws IOException {

        byte[] bytes = response.toString().getBytes(
                StandardCharsets.UTF_8
        );

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=utf-8"
        );

        exchange.getResponseHeaders().set(
                "Cache-Control",
                "no-store"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        try (var output = exchange.getResponseBody()) {

            output.write(bytes);
        }
    }
}