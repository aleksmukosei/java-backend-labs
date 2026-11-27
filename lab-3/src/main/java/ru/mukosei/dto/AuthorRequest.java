package ru.mukosei.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AuthorRequest(
        @NotBlank(message = "Имя автора не должно быть пустым") String name,
        @NotNull(message = "Укажите год рождения") Integer birthYear
) {
}
