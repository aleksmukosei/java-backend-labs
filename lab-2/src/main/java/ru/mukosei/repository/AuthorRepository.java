package ru.mukosei.repository;

import ru.mukosei.model.AuthorEntity;
import java.util.List;

public interface AuthorRepository {
    int save(AuthorEntity author);
    AuthorEntity findById(int id);
    AuthorEntity findByName(String name);
    List<AuthorEntity> findAll();
    boolean update(AuthorEntity author);
    void deleteById(int id);
}
