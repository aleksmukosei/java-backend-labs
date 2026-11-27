package ru.mukosei.repository;

import org.springframework.stereotype.Repository;
import ru.mukosei.exception.AuthorRepositoryException;
import ru.mukosei.model.AuthorEntity;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcAuthorRepository implements AuthorRepository {
    private final DataSource dataSource;

    public JdbcAuthorRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private Connection connect() throws SQLException {
        return dataSource.getConnection();
    }

    @Override
    public int save(AuthorEntity author) {
        try (var connection = connect(); var statement = connection.prepareStatement(
                "INSERT INTO author (name, birth_year) VALUES (?, ?) RETURNING id")) {
            statement.setString(1, author.name());
            statement.setInt(2, author.birthYear());
            try (var result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("INSERT не вернул id");
                }
                return result.getInt("id");
            }
        } catch (SQLException exception) {
            throw new AuthorRepositoryException("Не удалось сохранить автора", exception);
        }
    }

    @Override
    public Optional<AuthorEntity> findById(int id) {
        return findOne("SELECT id, name, birth_year FROM author WHERE id = ?", id);
    }

    @Override
    public Optional<AuthorEntity> findByName(String name) {
        return findOne("SELECT id, name, birth_year FROM author WHERE name = ? ORDER BY id LIMIT 1", name);
    }

    private Optional<AuthorEntity> findOne(String sql, Object value) {
        try (var connection = connect(); var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, value);
            try (var result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapAuthor(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new AuthorRepositoryException("Не удалось найти автора", exception);
        }
    }

    @Override
    public List<AuthorEntity> findAll() {
        try (var connection = connect(); var statement = connection.prepareStatement(
                "SELECT id, name, birth_year FROM author ORDER BY id"); var result = statement.executeQuery()) {
            List<AuthorEntity> authors = new ArrayList<>();
            while (result.next()) {
                authors.add(mapAuthor(result));
            }
            return authors;
        } catch (SQLException exception) {
            throw new AuthorRepositoryException("Не удалось получить список авторов", exception);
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
        } catch (SQLException exception) {
            throw new AuthorRepositoryException("Не удалось обновить автора", exception);
        }
    }

    @Override
    public void deleteById(int id) {
        try (var connection = connect(); var statement = connection.prepareStatement("DELETE FROM author WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new AuthorRepositoryException("Не удалось удалить автора", exception);
        }
    }
}
