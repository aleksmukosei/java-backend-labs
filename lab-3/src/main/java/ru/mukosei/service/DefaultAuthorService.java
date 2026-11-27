package ru.mukosei.service;

import org.springframework.stereotype.Service;
import ru.mukosei.exception.AuthorNotFoundException;
import ru.mukosei.model.AuthorEntity;
import ru.mukosei.repository.AuthorRepository;

import java.util.List;

@Service
public class DefaultAuthorService implements AuthorService {
    private final AuthorRepository repository;

    public DefaultAuthorService(AuthorRepository repository) {
        this.repository = repository;
    }

    @Override
    public int save(String name, int birthYear) {
        validateName(name);
        return repository.save(new AuthorEntity(name, birthYear));
    }

    @Override
    public AuthorEntity findById(int id) {
        validateId(id);
        return repository.findById(id)
                .orElseThrow(() -> new AuthorNotFoundException("Автор с id " + id + " не найден"));
    }

    @Override
    public AuthorEntity findByName(String name) {
        validateName(name);
        return repository.findByName(name)
                .orElseThrow(() -> new AuthorNotFoundException("Автор с именем " + name + " не найден"));
    }

    @Override
    public List<AuthorEntity> findAll() {
        return repository.findAll();
    }

    @Override
    public void update(AuthorEntity author) {
        if (author == null || author.id() == null) {
            throw new IllegalArgumentException("Для обновления требуется автор с id");
        }
        validateName(author.name());
        findById(author.id());
        if (!repository.update(author)) {
            throw new AuthorNotFoundException("Автор с id " + author.id() + " не найден");
        }
    }

    @Override
    public void deleteById(int id) {
        validateId(id);
        repository.deleteById(id);
    }

    private void validateId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Id автора должен быть положительным");
        }
    }

    private void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя автора не должно быть пустым");
        }
    }
}
