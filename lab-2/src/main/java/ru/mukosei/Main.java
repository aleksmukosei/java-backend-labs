package ru.mukosei;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.mukosei.model.AuthorEntity;
import ru.mukosei.repository.AuthorRepository;
import ru.mukosei.repository.JdbcAuthorRepository;

import java.io.IOException;
import java.util.Objects;
import java.util.Properties;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws IOException {
        var config = new Properties();
        try (var input = Main.class.getResourceAsStream("/database.properties")) {
            config.load(Objects.requireNonNull(input, "Отсутствует database.properties"));
        }
        var env = System.getenv();
        var schema = env.getOrDefault("DB_SCHEMA", config.getProperty("schema"));
        var poolConfig = new HikariConfig();
        poolConfig.setJdbcUrl(env.getOrDefault("DB_URL", config.getProperty("url")));
        poolConfig.setUsername(env.getOrDefault("DB_USER", config.getProperty("user")));
        poolConfig.setPassword(env.getOrDefault("DB_PASSWORD", config.getProperty("password")));
        poolConfig.setSchema(schema);
        poolConfig.setMaximumPoolSize(Integer.parseInt(config.getProperty("pool.maximumSize")));
        poolConfig.setMinimumIdle(Integer.parseInt(config.getProperty("pool.minimumIdle")));
        poolConfig.setPoolName("author-pool");

        try (var dataSource = new HikariDataSource(poolConfig)) {
            Flyway.configure()
                    .dataSource(dataSource)
                    .defaultSchema(schema)
                    .schemas(schema)
                    .locations("classpath:db/migration")
                    // Версия 0 позволяет применить V1 и к таблице из базовой лабораторной.
                    .baselineOnMigrate(true)
                    .baselineVersion("0")
                    .load()
                    .migrate();

            demonstrateCrud(new JdbcAuthorRepository(dataSource));
        }
    }

    private static void demonstrateCrud(AuthorRepository repository) {
        var author = new AuthorEntity("Антон Чехов", 1859);
        int id = repository.save(author);
        try {
            log.info("По id: {}", repository.findById(id));
            log.info("По имени: {}", repository.findByName(author.name()));
            var corrected = new AuthorEntity(id, author.name(), 1860);
            log.info("Год рождения исправлен: {}", repository.update(corrected));
            log.info("Все авторы: {}", repository.findAll());
        } finally {
            repository.deleteById(id);
        }
        log.info("После удаления: {}", repository.findById(id));
    }
}
