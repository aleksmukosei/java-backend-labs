package ru.mukosei.repository;

import ru.mukosei.model.AuthorEntity;

import java.util.List;
import java.util.Optional;

public interface AuthorRepository {
    int save(AuthorEntity author);

    Optional<AuthorEntity> findById(int id);

    Optional<AuthorEntity> findByName(String name);

    List<AuthorEntity> findAll();

    boolean update(AuthorEntity author);

    void deleteById(int id);
}
