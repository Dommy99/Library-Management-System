package com.librarymanagement.services;

import com.librarymanagement.repositories.GenreRepository;
import com.librarymanagement.models.Genre;

import java.sql.SQLException;
import java.util.List;

public class GenreService {

    private final GenreRepository genreRepository;

    public GenreService() {
        this.genreRepository = new GenreRepository();
    }

    public List<Genre> getAllGenres() throws SQLException {
        return genreRepository.getAllGenres();
    }
}