package com.librarymanagement.repositories;

import com.librarymanagement.database.DatabaseConnection;
import com.librarymanagement.models.Genre;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class GenreRepository {

    public List<Genre> getAllGenres() throws SQLException {

        List<Genre> genres = new ArrayList<>();

        String sql = "SELECT genreID, genreName " +
                     "FROM Genre ORDER BY genreName";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                Genre genre = new Genre(
                    results.getString("genreID"),
                    results.getString("genreName")
                );

                genres.add(genre);
            }
        }

        return genres;
    }
}
