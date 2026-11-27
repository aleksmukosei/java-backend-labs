package ru.mukosei.model;

public record AuthorEntity(Integer id, String name, int birthYear) {
    public AuthorEntity(String name, int birthYear) {
        this(null, name, birthYear);
    }
}
