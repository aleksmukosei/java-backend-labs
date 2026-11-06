package ru.mukosei;

import ru.mukosei.model.AuthorEntity;
import ru.mukosei.repository.JdbcAuthorRepository;

import java.io.IOException;
import java.util.Objects;
import java.util.Properties;

public class Main {
    public static void main(String[] args) throws IOException {
        var config = new Properties();
        try (var input = Main.class.getResourceAsStream("/database.properties")) {
            config.load(Objects.requireNonNull(input, "Отсутствует database.properties"));
        }
        var env = System.getenv();
        var repository = new JdbcAuthorRepository(
                env.getOrDefault("DB_URL", config.getProperty("url")),
                env.getOrDefault("DB_USER", config.getProperty("user")),
                env.getOrDefault("DB_PASSWORD", config.getProperty("password")));
        repository.initialize();

        var author = new AuthorEntity("Антон Чехов", 1859);
        int id = repository.save(author);
        try {
            System.out.println("По id: " + repository.findById(id));
            System.out.println("По имени: " + repository.findByName(author.name()));
            var corrected = new AuthorEntity(id, author.name(), 1860);
            System.out.println("Год рождения исправлен: " + repository.update(corrected));
            System.out.println("Все авторы: " + repository.findAll());
        } finally {
            repository.deleteById(id);
        }
        System.out.println("После удаления: " + repository.findById(id));
    }
}
