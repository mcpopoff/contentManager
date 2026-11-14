package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Запрос на создание корневого комментария к контенту")
public class CommentRequestDto {

    @NotBlank(message = "Тип контента обязателен (ARTICLE, VIDEO, PODCAST, EPISODE)")
    @Schema(description = "Тип контента", example = "ARTICLE")
    private String contentType;

    @NotNull(message = "ID контента обязателен")
    @Positive(message = "ID контента должен быть положительным числом")
    @Schema(description = "Идентификатор контента в PostgreSQL", example = "1")
    private Long contentId;

    @NotBlank(message = "Имя автора обязательно")
    @Size(max = 255, message = "Имя автора не должно превышать 255 символов")
    @Schema(description = "Автор комментария", example = "Алексей")
    private String author;

    @NotBlank(message = "Текст комментария обязателен")
    @Size(max = 2000, message = "Текст комментария не должен превышать 2000 символов")
    @Schema(description = "Текст комментария", example = "Отличный материал! Спасибо за статью.")
    private String text;

    @Schema(description = "Гибкие метаданные (device, reactions, tags, pinned и др.)", example = "{\"device\": \"mobile\", \"rating\": 5}")
    private Map<String, Object> metadata;
}
