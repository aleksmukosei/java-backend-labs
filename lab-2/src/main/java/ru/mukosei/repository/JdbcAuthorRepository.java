package ru.mukosei.repository;

import ru.mukosei.model.AuthorEntity;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class JdbcAuthorRepository implements AuthorRepository {
    private final String url;
    private final String user;
    private final String password;

    public JdbcAuthorRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public void initialize() {
        try (var connection = connect();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS author (
                        id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        name TEXT NOT NULL,
                        birth_year INTEGER NOT NULL
                    )
                    """);
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось создать таблицу author", e);
        }
    }

    @Override
    public int save(AuthorEntity author) {
        try (var connection = connect(); var statement = connection.prepareStatement(
                "INSERT INTO author (name, birth_year) VALUES (?, ?) RETURNING id")) {
            statement.setString(1, author.name());
            statement.setInt(2, author.birthYear());
            try (var result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("INSERT не вернул id");
                return result.getInt("id");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось сохранить автора", e);
        }
    }

    @Override
    public AuthorEntity findById(int id) {
        return findOne("SELECT id, name, birth_year FROM author WHERE id = ?", id);
    }

    @Override
    public AuthorEntity findByName(String name) {
        return findOne("SELECT id, name, birth_year FROM author WHERE name = ? ORDER BY id LIMIT 1", name);
    }

    private AuthorEntity findOne(String sql, Object value) {
        try (var connection = connect(); var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, value);
            try (var result = statement.executeQuery()) {
                return result.next() ? mapAuthor(result) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось найти автора", e);
        }
    }

    @Override
    public List<AuthorEntity> findAll() {
        try (var connection = connect(); var statement = connection.prepareStatement(
                "SELECT id, name, birth_year FROM author ORDER BY id"); var result = statement.executeQuery()) {
            List<AuthorEntity> authors = new ArrayList<>();
            while (result.next()) authors.add(mapAuthor(result));
            return authors;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось получить список авторов", e);
        }
    }

    private AuthorEntity mapAuthor(ResultSet result) throws SQLException {
        return new AuthorEntity(result.getInt("id"), result.getString("name"), result.getInt("birth_year"));
    }

    @Override
    public boolean update(AuthorEntity author) {
        try (var connection = connect(); var statement = connection.prepareStatement(
                "UPDATE author SET name = ?, birth_year = ? WHERE id = ?")) {
            statement.setString(1, author.name());
            statement.setInt(2, author.birthYear());
            statement.setObject(3, author.id(), Types.INTEGER);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось обновить автора", e);
        }
    }

    @Override
    public void deleteById(int id) {
        try (var connection = connect(); var statement = connection.prepareStatement("DELETE FROM author WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось удалить автора", e);
        }
    }
}
