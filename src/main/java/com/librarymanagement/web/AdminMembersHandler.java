package com.librarymanagement.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.LibraryUser;
import com.librarymanagement.models.Member;
import com.librarymanagement.services.MemberService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class AdminMembersHandler implements HttpHandler {

    @FunctionalInterface
    public interface AdminAuthorizer {
        boolean authorize(HttpExchange exchange) throws IOException;
    }

    private final AdminAuthorizer authorizer;

    public AdminMembersHandler(AdminAuthorizer authorizer) {
        this.authorizer = authorizer;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {

        if (!"/api/admin/members".equals(
                exchange.getRequestURI().getPath())) {

            sendError(exchange, 404, "Not found.");
            return;
        }

        if (!authorizer.authorize(exchange)) {
            return;
        }

        switch (exchange.getRequestMethod()) {
            case "GET" -> getMembers(exchange);
            case "POST" -> addMember(exchange);
            case "PUT" -> updateMember(exchange);
            case "PATCH" -> changeMemberStatus(exchange);
            default -> {
                exchange.getResponseHeaders().set(
                        "Allow", "GET, POST, PUT, PATCH"
                );

                sendError(exchange, 405, "Method not allowed.");
            }
        }
    }

    private void getMembers(HttpExchange exchange) throws IOException {

        try (Connection connection = DatabaseConnection.getConnection()) {

            JsonObject result = new JsonObject();
            JsonArray members = loadMembers(connection);

            result.add("members", members);
            result.addProperty("totalMembers", members.size());

            int active = 0;
            int inactive = 0;
            int suspended = 0;
            int withLoans = 0;

            for (int i = 0; i < members.size(); i++) {

                JsonObject member = members.get(i).getAsJsonObject();
                String status = member.get("status").getAsString();

                switch (status) {
                    case "Active" -> active++;
                    case "Inactive" -> inactive++;
                    case "Suspended" -> suspended++;
                }

                if (member.get("activeLoans").getAsInt() > 0) {
                    withLoans++;
                }
            }

            result.addProperty("activeMembers", active);
            result.addProperty("inactiveMembers", inactive);
            result.addProperty("suspendedMembers", suspended);
            result.addProperty("membersWithLoans", withLoans);

            send(exchange, 200, result);

        } catch (SQLException e) {

            System.err.println("Unable to load members: " + e);

            sendError(
                    exchange,
                    500,
                    "Unable to load member information."
            );
        }
    }

    private void addMember(HttpExchange exchange) throws IOException {

        try {
            JsonObject request = readJson(exchange);

            String firstName = requiredString(request, "firstName");
            String lastName = requiredString(request, "lastName");
            String email = requiredString(request, "email");
            String password = requiredString(request, "password");
            String phone = optionalString(request, "phone");

            validateMemberFields(firstName, lastName, email, phone);

            if (password.length() < 8) {
                throw new IllegalArgumentException(
                        "Password must contain at least 8 characters."
                );
            }

            LibraryUser user = new LibraryUser();

            user.setUserName(email);
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setEmail(email);
            user.setPhoneNumber(phone.isEmpty() ? null : phone);
            user.setPasswordHash(password);

            Member member = new Member();
            member.setMaxBooksAllowed(4);

            new MemberService().registerMember(user, member);

            JsonObject result = new JsonObject();
            result.addProperty(
                    "message",
                    "Member created successfully."
            );

            send(exchange, 201, result);

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendError(exchange, 400, e.getMessage());

        } catch (SQLException e) {

            handleDatabaseError(exchange, e);
        }
    }

    private void updateMember(HttpExchange exchange) throws IOException {

        try {
            JsonObject request = readJson(exchange);

            String id = requiredString(request, "id");
            String firstName = requiredString(request, "firstName");
            String lastName = requiredString(request, "lastName");
            String email = requiredString(request, "email");
            String phone = optionalString(request, "phone");

            validateMemberFields(firstName, lastName, email, phone);

            try (Connection connection = DatabaseConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    if (!isRegularMember(connection, id)) {

                        connection.rollback();

                        sendError(
                                exchange,
                                403,
                                "This account cannot be edited through Member Management."
                        );

                        return;
                    }

                    String sql = """
                            UPDATE LibraryUser
                            SET firstName = ?,
                                lastName = ?,
                                email = ?,
                                userName = CASE
                                    WHEN userName = email THEN ?
                                    ELSE userName
                                END,
                                phoneNumber = ?
                            WHERE userID = (
                                SELECT userID
                                FROM Member
                                WHERE memberID = ?
                            )
                            AND roleID = 1
                            """;

                    try (PreparedStatement statement =
                                 connection.prepareStatement(sql)) {

                        statement.setString(1, firstName);
                        statement.setString(2, lastName);
                        statement.setString(3, email);
                        statement.setString(4, email);
                        statement.setString(
                                5,
                                phone.isEmpty() ? null : phone
                        );
                        statement.setString(6, id);

                        if (statement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "Member update did not affect exactly one account."
                            );
                        }
                    }

                    connection.commit();

                    JsonObject result = new JsonObject();

                    result.addProperty(
                            "message",
                            "Member updated successfully."
                    );

                    send(exchange, 200, result);

                } catch (SQLException | RuntimeException e) {

                    connection.rollback();
                    throw e;
                }
            }

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendError(exchange, 400, e.getMessage());

        } catch (SQLException e) {

            handleDatabaseError(exchange, e);
        }
    }

    private void changeMemberStatus(HttpExchange exchange)
            throws IOException {

        try {
            JsonObject request = readJson(exchange);

            String id = requiredString(request, "id");
            String status = requiredString(request, "status");

            if (!status.equals("Active") &&
                    !status.equals("Inactive") &&
                    !status.equals("Suspended")) {

                throw new IllegalArgumentException(
                        "Status must be Active, Inactive, or Suspended."
                );
            }

            try (Connection connection = DatabaseConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    if (!isRegularMember(connection, id)) {

                        connection.rollback();

                        sendError(
                                exchange,
                                403,
                                "Administrator and employee accounts cannot be modified here."
                        );

                        return;
                    }

                    String membershipSql = """
                            UPDATE Member
                            SET membershipStatus = ?
                            WHERE memberID = ?
                            """;

                    try (PreparedStatement statement =
                                 connection.prepareStatement(membershipSql)) {

                        statement.setString(1, status);
                        statement.setString(2, id);

                        if (statement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "Membership status update failed."
                            );
                        }
                    }

                    String accountStatus =
                            status.equals("Active") ? "Active" : "Inactive";

                    String accountSql = """
                            UPDATE LibraryUser
                            SET accountStatus = ?
                            WHERE userID = (
                                SELECT userID
                                FROM Member
                                WHERE memberID = ?
                            )
                            AND roleID = 1
                            """;

                    try (PreparedStatement statement =
                                 connection.prepareStatement(accountSql)) {

                        statement.setString(1, accountStatus);
                        statement.setString(2, id);

                        if (statement.executeUpdate() != 1) {
                            throw new SQLException(
                                    "Account status update failed."
                            );
                        }
                    }

                    connection.commit();

                    JsonObject result = new JsonObject();

                    result.addProperty(
                            "message",
                            "Membership status updated successfully."
                    );

                    send(exchange, 200, result);

                } catch (SQLException | RuntimeException e) {

                    connection.rollback();
                    throw e;
                }
            }

        } catch (IllegalArgumentException | IllegalStateException e) {

            sendError(exchange, 400, e.getMessage());

        } catch (SQLException e) {

            handleDatabaseError(exchange, e);
        }
    }

    private boolean isRegularMember(
            Connection connection,
            String memberID
    ) throws SQLException {

        String sql = """
                SELECT u.roleID
                FROM Member m
                JOIN LibraryUser u ON m.userID = u.userID
                WHERE m.memberID = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, memberID);

            try (ResultSet results = statement.executeQuery()) {

                return results.next() &&
                        results.getInt("roleID") == 1;
            }
        }
    }

    private JsonArray loadMembers(Connection connection)
            throws SQLException {

        String sql = """
                SELECT
                    m.memberID,
                    u.firstName,
                    u.lastName,
                    u.email,
                    u.phoneNumber,
                    u.roleID,
                    m.registrationDate,
                    m.membershipStatus,
                    m.maxBooksAllowed,
                    (
                        SELECT COUNT(*)
                        FROM BorrowTransaction bt
                        WHERE bt.memberID = m.memberID
                          AND bt.returnDate IS NULL
                    ) AS activeLoans
                FROM Member m
                JOIN LibraryUser u ON m.userID = u.userID
                ORDER BY u.lastName, u.firstName
                """;

        JsonArray members = new JsonArray();

        try (PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {

                JsonObject member = new JsonObject();

                member.addProperty(
                        "id",
                        results.getString("memberID")
                );

                member.addProperty(
                        "firstName",
                        results.getString("firstName")
                );

                member.addProperty(
                        "lastName",
                        results.getString("lastName")
                );

                member.addProperty(
                        "email",
                        results.getString("email")
                );

                member.addProperty(
                        "phone",
                        results.getString("phoneNumber")
                );

                member.addProperty(
                        "roleID",
                        results.getInt("roleID")
                );

                member.addProperty(
                        "joined",
                        results.getDate("registrationDate").toString()
                );

                member.addProperty(
                        "status",
                        results.getString("membershipStatus")
                );

                member.addProperty(
                        "maxBooksAllowed",
                        results.getInt("maxBooksAllowed")
                );

                member.addProperty(
                        "activeLoans",
                        results.getInt("activeLoans")
                );

                members.add(member);
            }
        }

        return members;
    }

    private static JsonObject readJson(HttpExchange exchange)
            throws IOException {

        try (InputStreamReader reader = new InputStreamReader(
                exchange.getRequestBody(),
                StandardCharsets.UTF_8)) {

            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static String requiredString(
            JsonObject object,
            String key
    ) {

        if (!object.has(key) || object.get(key).isJsonNull()) {
            throw new IllegalArgumentException(
                    "Missing required field: " + key
            );
        }

        String value = object.get(key).getAsString().trim();

        if (value.isEmpty()) {
            throw new IllegalArgumentException(
                    "Required field cannot be empty: " + key
            );
        }

        return value;
    }

    private static String optionalString(
            JsonObject object,
            String key
    ) {

        if (!object.has(key) || object.get(key).isJsonNull()) {
            return "";
        }

        return object.get(key).getAsString().trim();
    }

    private static void validateMemberFields(
            String firstName,
            String lastName,
            String email,
            String phone
    ) {

        if (firstName.length() > 100 ||
                lastName.length() > 100 ||
                email.length() > 255 ||
                phone.length() > 25) {

            throw new IllegalArgumentException(
                    "One or more fields exceed the allowed length."
            );
        }

        if (!email.contains("@") || email.contains(" ")) {

            throw new IllegalArgumentException(
                    "Enter a valid email address."
            );
        }
    }

    private static void handleDatabaseError(
            HttpExchange exchange,
            SQLException e
    ) throws IOException {

        System.err.println("Member management database error: " + e);

        if (e.getErrorCode() == 2601 ||
                e.getErrorCode() == 2627) {

            sendError(
                    exchange,
                    409,
                    "An account with this email or username already exists."
            );

        } else {

            sendError(
                    exchange,
                    500,
                    "Unable to complete the member operation."
            );
        }
    }

    private static void sendError(
            HttpExchange exchange,
            int status,
            String message
    ) throws IOException {

        JsonObject result = new JsonObject();
        result.addProperty("error", message);

        send(exchange, status, result);
    }

    private static void send(
            HttpExchange exchange,
            int status,
            JsonObject body
    ) throws IOException {

        byte[] bytes = body.toString().getBytes(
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