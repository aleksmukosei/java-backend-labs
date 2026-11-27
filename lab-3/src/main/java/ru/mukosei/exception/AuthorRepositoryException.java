package ru.mukosei.exception;

public class AuthorRepositoryException extends RuntimeException {
    public AuthorRepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
