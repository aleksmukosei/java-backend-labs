package ru.mukosei.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.mukosei.exception.AuthorRepositoryException;
import ru.mukosei.model.AuthorEntity;
import ru.mukosei.repository.AuthorRepository;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                + "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration"
})
@AutoConfigureMockMvc
class AuthorControllerTest {
    private static final AuthorEntity AUTHOR = new AuthorEntity(10, "Антон Чехов", 1859);
    private static final AuthorEntity NEW_AUTHOR = new AuthorEntity("Антон Чехов", 1859);
    private static final AuthorEntity UPDATED_AUTHOR = new AuthorEntity(10, "Антон Чехов", 1860);
    private static final String CREATE_JSON = """
            {"name":"Антон Чехов","birthYear":1859}
            """;
    private static final String UPDATE_JSON = """
            {"name":"Антон Чехов","birthYear":1860}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthorRepository repository;

    @Test
    void saveReturnsCreatedAuthorAndLocation() throws Exception {
        when(repository.save(NEW_AUTHOR)).thenReturn(AUTHOR.id());

        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON).content(CREATE_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/authors/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value(AUTHOR.name()))
                .andExpect(jsonPath("$.birthYear").value(1859));

        verify(repository).save(NEW_AUTHOR);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"name\":null,\"birthYear\":1860}",
            "{\"name\":\"\",\"birthYear\":1860}",
            "{\"name\":\"   \",\"birthYear\":1860}",
            "{\"birthYear\":1860}",
            "{\"name\":\"Автор\"}",
            "{\"name\":\"Автор\",\"birthYear\":null}",
            "{\"name\":\"Автор\",\"birthYear\":\"unknown\"}",
            "{\"name\":\"Автор\",\"birthYear\":2147483648}",
            "{\"name\":\"Автор\",\"birthYear\":1860.5}",
            "{",
            ""
    })
    void saveRejectsInvalidBody(String body) throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(repository);
    }

    @Test
    void saveExplainsMissingName() throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"birthYear\":1860}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("name: Имя автора не должно быть пустым"));

        verifyNoInteractions(repository);
    }

    @Test
    void saveExplainsMissingBirthYear() throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Антон Чехов\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("birthYear: Укажите год рождения"));

        verifyNoInteractions(repository);
    }

    @Test
    void findByIdReturnsAuthor() throws Exception {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.of(AUTHOR));

        mockMvc.perform(get("/authors/{id}", AUTHOR.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value(AUTHOR.name()))
                .andExpect(jsonPath("$.birthYear").value(1859));
    }

    @Test
    void findByIdReturnsNotFound() throws Exception {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.empty());

        mockMvc.perform(get("/authors/{id}", AUTHOR.id()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Автор с id 10 не найден"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc", "2147483648"})
    void findByIdRejectsInvalidId(String id) throws Exception {
        mockMvc.perform(get("/authors/{id}", id))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(repository);
    }

    @Test
    void findByNameReturnsAuthor() throws Exception {
        when(repository.findByName(AUTHOR.name())).thenReturn(Optional.of(AUTHOR));

        mockMvc.perform(get("/authors/by-name").param("name", AUTHOR.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value(AUTHOR.name()));
    }

    @Test
    void findByNameReturnsNotFound() throws Exception {
        when(repository.findByName(AUTHOR.name())).thenReturn(Optional.empty());

        mockMvc.perform(get("/authors/by-name").param("name", AUTHOR.name()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void findByNameRejectsBlankName(String name) throws Exception {
        mockMvc.perform(get("/authors/by-name").param("name", name))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(repository);
    }

    @Test
    void findByNameRequiresParameter() throws Exception {
        mockMvc.perform(get("/authors/by-name"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(repository);
    }

    @Test
    void findAllReturnsAuthors() throws Exception {
        when(repository.findAll()).thenReturn(List.of(AUTHOR));

        mockMvc.perform(get("/authors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void findAllReturnsEmptyArray() throws Exception {
        when(repository.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/authors"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void updateReturnsNoContent() throws Exception {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.of(AUTHOR));
        when(repository.update(UPDATED_AUTHOR)).thenReturn(true);

        mockMvc.perform(put("/authors/{id}", AUTHOR.id())
                        .contentType(MediaType.APPLICATION_JSON).content(UPDATE_JSON))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(repository).update(UPDATED_AUTHOR);
    }

    @Test
    void updateReturnsNotFound() throws Exception {
        when(repository.findById(AUTHOR.id())).thenReturn(Optional.empty());

        mockMvc.perform(put("/authors/{id}", AUTHOR.id())
                        .contentType(MediaType.APPLICATION_JSON).content(UPDATE_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateRejectsInvalidBody() throws Exception {
        mockMvc.perform(put("/authors/10").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(repository);
    }

    @Test
    void deleteByIdReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/authors/{id}", AUTHOR.id()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(repository).deleteById(AUTHOR.id());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void deleteByIdRejectsInvalidId(String id) throws Exception {
        mockMvc.perform(delete("/authors/{id}", id))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(repository);
    }

    @Test
    void repositoryFailureReturnsInternalServerError() throws Exception {
        when(repository.findAll()).thenThrow(new AuthorRepositoryException(
                "SQL: internal details", new SQLException("Connection lost")));

        mockMvc.perform(get("/authors"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("Не удалось выполнить операцию с хранилищем авторов"));
    }
}
