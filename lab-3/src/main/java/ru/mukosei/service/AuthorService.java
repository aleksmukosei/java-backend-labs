package ru.mukosei.service;

import ru.mukosei.model.AuthorEntity;

import java.util.List;

public interface AuthorService {
    int save(String name, int birthYear);

    AuthorEntity findById(int id);

    AuthorEntity findByName(String name);

    List<AuthorEntity> findAll();

    void update(AuthorEntity author);

    void deleteById(int id);
}
