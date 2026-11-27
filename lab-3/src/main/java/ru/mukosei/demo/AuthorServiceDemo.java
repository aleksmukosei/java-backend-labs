package ru.mukosei.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.mukosei.exception.AuthorNotFoundException;
import ru.mukosei.model.AuthorEntity;
import ru.mukosei.service.AuthorService;

import java.util.UUID;

public class AuthorServiceDemo {
    private static final Logger log = LoggerFactory.getLogger(AuthorServiceDemo.class);

    private final AuthorService service;

    public AuthorServiceDemo(AuthorService service) {
        this.service = service;
    }

    public void run() {
        log.info("Демонстрация методов AuthorService");
        String name = "Антон Чехов (демо " + UUID.randomUUID() + ")";
        int id = service.save(name, 1859);
        log.info("Создан автор с id {}", id);

        try {
            log.info("По id: {}", service.findById(id));
            log.info("По имени: {}", service.findByName(name));
            service.update(new AuthorEntity(id, name, 1860));
            log.info("После исправления года рождения: {}", service.findById(id));
            log.info("Все авторы: {}", service.findAll());
        } finally {
            service.deleteById(id);
            log.info("Демонстрационный автор удалён: id {}", id);
        }

        demonstrateMissingAuthor(id, name);
        log.info("Демонстрация завершена");
    }

    private void demonstrateMissingAuthor(int id, String name) {
        try {
            service.findById(id);
        } catch (AuthorNotFoundException exception) {
            log.info("Ожидаемое исключение при поиске удалённого автора: {}", exception.getMessage());
        }

        try {
            service.update(new AuthorEntity(id, name, 1860));
        } catch (AuthorNotFoundException exception) {
            log.info("Ожидаемое исключение при обновлении удалённого автора: {}", exception.getMessage());
        }
    }
}
