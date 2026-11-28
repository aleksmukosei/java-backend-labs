package ru.mukosei.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mukosei.model.AuthorEntity;
import ru.mukosei.repository.AuthorRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Testcontainers(disabledWithoutDocker = true)
class AuthorControllerPostgresTest {
    private static final AuthorEntity NEW_AUTHOR = new AuthorEntity("Антон Чехов", 1859);
    private static final String CREATE_JSON = """
            {"name":"Антон Чехов","birthYear":1859}
            """;
    private static final String UPDATE_JSON = """
            {"name":"Антон Павлович Чехов","birthYear":1860}
            """;

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18")
            .withDatabaseName("authors")
            .withUsername("author_test")
            .withPassword("author-test-password");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthorRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.hikari.schema", () -> "library");
        registry.add("spring.flyway.default-schema", () -> "library");
        registry.add("spring.flyway.schemas", () -> "library");
    }

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE library.author RESTART IDENTITY");
    }

    @Test
    void completeCrudPersistsChangesInPostgres() throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON).content(CREATE_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/authors/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value(NEW_AUTHOR.name()))
                .andExpect(jsonPath("$.birthYear").value(1859));

        mockMvc.perform(get("/authors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(NEW_AUTHOR.name()))
                .andExpect(jsonPath("$.birthYear").value(1859));

        mockMvc.perform(get("/authors/by-name").param("name", NEW_AUTHOR.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/authors/1").contentType(MediaType.APPLICATION_JSON).content(UPDATE_JSON))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get("/authors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Антон Павлович Чехов"))
                .andExpect(jsonPath("$[0].birthYear").value(1860));

        mockMvc.perform(delete("/authors/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get("/authors/1"))
                .andExpect(status().isNotFound());

        assertEquals(List.of(), repository.findAll());
    }

    @Test
    void missingAuthorReturnsNotFoundForReadsAndUpdate() throws Exception {
        mockMvc.perform(get("/authors/100"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Автор с id 100 не найден"));

        mockMvc.perform(get("/authors/by-name").param("name", NEW_AUTHOR.name()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(put("/authors/100").contentType(MediaType.APPLICATION_JSON).content(UPDATE_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertEquals(List.of(), repository.findAll());
    }

    @Test
    void repeatedDeleteIsIdempotent() throws Exception {
        int id = repository.save(NEW_AUTHOR);

        mockMvc.perform(delete("/authors/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/authors/{id}", id))
                .andExpect(status().isNoContent());

        assertTrue(repository.findById(id).isEmpty());
    }

    @Test
    void findByNameReturnsLowestIdForDuplicateNames() throws Exception {
        int firstId = repository.save(NEW_AUTHOR);
        repository.save(new AuthorEntity(NEW_AUTHOR.name(), 1860));

        mockMvc.perform(get("/authors/by-name").param("name", NEW_AUTHOR.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.birthYear").value(1859));
    }

    @Test
    void quotesInNameAreStoredAndSearchedLiterally() throws Exception {
        var author = new AuthorEntity("О'Генри'; DROP TABLE author; --", 1862);
        int id = repository.save(author);

        mockMvc.perform(get("/authors/by-name").param("name", author.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(author.name()));

        assertEquals(1, repository.findAll().size());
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
    void invalidRequestDoesNotCreateAuthor(String body) throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        assertEquals(List.of(), repository.findAll());
    }

    @Test
    void saveExplainsMissingName() throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"birthYear\":1860}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("name: Имя автора не должно быть пустым"));

        assertEquals(List.of(), repository.findAll());
    }

    @Test
    void saveExplainsMissingBirthYear() throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Антон Чехов\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("birthYear: Укажите год рождения"));

        assertEquals(List.of(), repository.findAll());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc", "2147483648"})
    void invalidIdDoesNotChangeAuthors(String id) throws Exception {
        int authorId = repository.save(NEW_AUTHOR);

        mockMvc.perform(get("/authors/{id}", id))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/authors/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON).content(UPDATE_JSON))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/authors/{id}", id))
                .andExpect(status().isBadRequest());

        assertEquals(List.of(new AuthorEntity(authorId, NEW_AUTHOR.name(), NEW_AUTHOR.birthYear())),
                repository.findAll());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void findByNameRejectsMissingOrBlankName(String name) throws Exception {
        var request = get("/authors/by-name");
        if (name != null) {
            request.param("name", name);
        }

        mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void invalidUpdatePreservesAuthor() throws Exception {
        int id = repository.save(NEW_AUTHOR);

        mockMvc.perform(put("/authors/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        assertEquals(new AuthorEntity(id, NEW_AUTHOR.name(), NEW_AUTHOR.birthYear()),
                repository.findById(id).orElseThrow());
    }

    @Test
    void databaseFailureReturnsInternalServerError() throws Exception {
        // Ошибка создаётся только во временной БД Testcontainers; таблица восстанавливается в finally.
        jdbcTemplate.execute("ALTER TABLE library.author RENAME TO author_unavailable");
        try {
            mockMvc.perform(get("/authors"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.status").value(500))
                    .andExpect(jsonPath("$.detail").value("Не удалось выполнить операцию с хранилищем авторов"));
        } finally {
            jdbcTemplate.execute("ALTER TABLE library.author_unavailable RENAME TO author");
        }
    }

    @Test
    void findAllReturnsEmptyArray() throws Exception {
        mockMvc.perform(get("/authors"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void repositoryReportsUpdateOfMissingAuthor() {
        assertFalse(repository.update(new AuthorEntity(100, NEW_AUTHOR.name(), 1860)));
    }

    @Test
    void authorsBeforeCommonEraAreSupported() throws Exception {
        mockMvc.perform(post("/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Аристотель\",\"birthYear\":-384}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.birthYear").value(-384));

        assertEquals(-384, repository.findById(1).orElseThrow().birthYear());
    }
}
