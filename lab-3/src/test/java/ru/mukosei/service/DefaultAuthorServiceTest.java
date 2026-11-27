package ru.mukosei.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.mukosei.exception.AuthorNotFoundException;
import ru.mukosei.exception.AuthorRepositoryException;
import ru.mukosei.model.AuthorEntity;
import ru.mukosei.repository.AuthorRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultAuthorServiceTest {
    private static final AuthorEntity AUTHOR = new AuthorEntity(10, "Антон Чехов", 1859);
    private static final AuthorEntity NEW_AUTHOR = new AuthorEntity("Антон Чехов", 1859);
    private static final AuthorEntity UPDATED_AUTHOR = new AuthorEntity(10, "Антон Чехов", 1860);

    @Mock
    private AuthorRepository repository;

    @InjectMocks
    private DefaultAuthorService service;

    @Test
    void saveReturnsGeneratedId() {
        when(repository.save(NEW_AUTHOR)).thenReturn(AUTHOR.id());

        assertEquals(AUTHOR.id().intValue(), service.save(NEW_AUTHOR.name(), NEW_AUTHOR.birthYear()));

        verify(repository).save(NEW_AUTHOR);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void saveRejectsBlankName(String name) {
        assertThrows(IllegalArgumentException.class, () -> service.save(name, 1860));

        verifyNoInteractions(repository);
    }

    @Test
    void savePropagatesRepositoryFailure() {
        var failure = repositoryFailure();
        when(repository.save(NEW_AUTHOR)).thenThrow(failure);

        assertSame(failure, assertThrows(AuthorRepositoryException.class,
                () -> service.save(NEW_AUTHOR.name(), NEW_AUTHOR.birthYear())));
    }

    @Test
    void findByIdReturnsAuthor() {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.of(AUTHOR));

        assertEquals(AUTHOR, service.findById(AUTHOR.id()));

        verify(repository).findById(AUTHOR.id());
    }

    @Test
    void findByIdThrowsWhenAuthorIsMissing() {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.empty());

        var exception = assertThrows(AuthorNotFoundException.class, () -> service.findById(AUTHOR.id()));

        assertEquals("Автор с id 10 не найден", exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void findByIdRejectsNonPositiveId(int id) {
        assertThrows(IllegalArgumentException.class, () -> service.findById(id));

        verifyNoInteractions(repository);
    }

    @Test
    void findByIdPropagatesRepositoryFailure() {
        var failure = repositoryFailure();
        when(repository.findById(AUTHOR.id())).thenThrow(failure);

        assertSame(failure, assertThrows(AuthorRepositoryException.class,
                () -> service.findById(AUTHOR.id())));
    }

    @Test
    void findByNameReturnsAuthor() {
        when(repository.findByName(AUTHOR.name())).thenReturn(Optional.of(AUTHOR));

        assertEquals(AUTHOR, service.findByName(AUTHOR.name()));

        verify(repository).findByName(AUTHOR.name());
    }

    @Test
    void findByNameThrowsWhenAuthorIsMissing() {
        when(repository.findByName(AUTHOR.name())).thenReturn(Optional.empty());

        var exception = assertThrows(AuthorNotFoundException.class, () -> service.findByName(AUTHOR.name()));

        assertEquals("Автор с именем Антон Чехов не найден", exception.getMessage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void findByNameRejectsBlankName(String name) {
        assertThrows(IllegalArgumentException.class, () -> service.findByName(name));

        verifyNoInteractions(repository);
    }

    @Test
    void findByNamePropagatesRepositoryFailure() {
        var failure = repositoryFailure();
        when(repository.findByName(AUTHOR.name())).thenThrow(failure);

        assertSame(failure, assertThrows(AuthorRepositoryException.class,
                () -> service.findByName(AUTHOR.name())));
    }

    @Test
    void findAllReturnsAuthors() {
        var authors = List.of(AUTHOR, new AuthorEntity(11, "Лев Толстой", 1828));
        when(repository.findAll()).thenReturn(authors);

        assertEquals(authors, service.findAll());

        verify(repository).findAll();
    }

    @Test
    void findAllReturnsEmptyList() {
        when(repository.findAll()).thenReturn(List.of());

        assertEquals(List.of(), service.findAll());
    }

    @Test
    void findAllPropagatesRepositoryFailure() {
        var failure = repositoryFailure();
        when(repository.findAll()).thenThrow(failure);

        assertSame(failure, assertThrows(AuthorRepositoryException.class, service::findAll));
    }

    @Test
    void updateChecksExistenceBeforeWriting() {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.of(AUTHOR));
        when(repository.update(UPDATED_AUTHOR)).thenReturn(true);

        assertDoesNotThrow(() -> service.update(UPDATED_AUTHOR));

        var order = inOrder(repository);
        order.verify(repository).findById(AUTHOR.id());
        order.verify(repository).update(UPDATED_AUTHOR);
    }

    @Test
    void updateThrowsWithoutWritingWhenAuthorIsMissing() {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.empty());

        assertThrows(AuthorNotFoundException.class, () -> service.update(UPDATED_AUTHOR));

        verify(repository, never()).update(UPDATED_AUTHOR);
    }

    @Test
    void updateThrowsIfAuthorWasDeletedAfterLookup() {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.of(AUTHOR));
        when(repository.update(UPDATED_AUTHOR)).thenReturn(false);

        assertThrows(AuthorNotFoundException.class, () -> service.update(UPDATED_AUTHOR));
    }

    @Test
    void updateRejectsNullAuthor() {
        assertThrows(IllegalArgumentException.class, () -> service.update(null));

        verifyNoInteractions(repository);
    }

    @Test
    void updateRejectsMissingId() {
        assertThrows(IllegalArgumentException.class, () -> service.update(NEW_AUTHOR));

        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void updateRejectsNonPositiveId(int id) {
        var author = new AuthorEntity(id, AUTHOR.name(), AUTHOR.birthYear());

        assertThrows(IllegalArgumentException.class, () -> service.update(author));

        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void updateRejectsBlankName(String name) {
        var author = new AuthorEntity(AUTHOR.id(), name, AUTHOR.birthYear());

        assertThrows(IllegalArgumentException.class, () -> service.update(author));

        verifyNoInteractions(repository);
    }

    @Test
    void updatePropagatesRepositoryFailure() {
        var failure = repositoryFailure();
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.of(AUTHOR));
        when(repository.update(UPDATED_AUTHOR)).thenThrow(failure);

        assertSame(failure, assertThrows(AuthorRepositoryException.class,
                () -> service.update(UPDATED_AUTHOR)));
    }

    @Test
    void deleteByIdDelegatesToRepository() {
        assertDoesNotThrow(() -> service.deleteById(AUTHOR.id()));

        verify(repository).deleteById(AUTHOR.id());
    }

    @Test
    void deleteByIdAllowsMissingAuthor() {
        assertDoesNotThrow(() -> service.deleteById(Integer.MAX_VALUE));

        verify(repository).deleteById(Integer.MAX_VALUE);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void deleteByIdRejectsNonPositiveId(int id) {
        assertThrows(IllegalArgumentException.class, () -> service.deleteById(id));

        verifyNoInteractions(repository);
    }

    @Test
    void deleteByIdPropagatesRepositoryFailure() {
        var failure = repositoryFailure();
        doThrow(failure).when(repository).deleteById(AUTHOR.id());

        assertSame(failure, assertThrows(AuthorRepositoryException.class,
                () -> service.deleteById(AUTHOR.id())));
    }

    private AuthorRepositoryException repositoryFailure() {
        return new AuthorRepositoryException("Ошибка БД", new SQLException("Connection lost"));
    }
}
