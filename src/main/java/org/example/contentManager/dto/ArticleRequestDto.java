package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Запрос на создание или обновление статьи")
public class ArticleRequestDto {

    @NotBlank(message = "Заголовок статьи обязателен")
    @Size(max = 255, message = "Заголовок не должен превышать 255 символов")
    @Schema(description = "Заголовок статьи", example = "Введение в Spring Boot 4")
    private String title;

    @NotBlank(message = "Текст статьи обязателен")
    @Schema(description = "Текст статьи", example = "Полное руководство по разработке веб-приложений...")
    private String content;

    @NotBlank(message = "Автор обязателен")
    @Size(max = 255, message = "Имя автора не должно превышать 255 символов")
    @Schema(description = "Автор статьи", example = "Иван Иванов")
    private String author;

    @NotNull(message = "Дата публикации обязательна")
    @Schema(description = "Дата публикации (UTC)", example = "2026-11-14T10:00:00Z")
    private Instant publishedAt;
}
