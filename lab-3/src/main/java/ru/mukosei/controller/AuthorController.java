package ru.mukosei.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mukosei.dto.AuthorRequest;
import ru.mukosei.model.AuthorEntity;
import ru.mukosei.service.AuthorService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/authors")
public class AuthorController {
    private final AuthorService service;

    public AuthorController(AuthorService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AuthorEntity> save(@Valid @RequestBody AuthorRequest request) {
        int id = service.save(request.name(), request.birthYear());
        var author = new AuthorEntity(id, request.name(), request.birthYear());
        return ResponseEntity.created(URI.create("/authors/" + id)).body(author);
    }

    @GetMapping("/{id}")
    public AuthorEntity findById(@PathVariable int id) {
        return service.findById(id);
    }

    @GetMapping("/by-name")
    public AuthorEntity findByName(@RequestParam String name) {
        return service.findByName(name);
    }

    @GetMapping
    public List<AuthorEntity> findAll() {
        return service.findAll();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable int id, @Valid @RequestBody AuthorRequest request) {
        service.update(new AuthorEntity(id, request.name(), request.birthYear()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable int id) {
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
