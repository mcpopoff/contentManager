package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Данные статьи")
public class ArticleResponseDto {

    @Schema(description = "Идентификатор статьи", example = "1")
    private Long id;

    @Schema(description = "Заголовок статьи", example = "Введение в Spring Boot 4")
    private String title;

    @Schema(description = "Текст статьи", example = "Полное руководство по разработке веб-приложений...")
    private String content;

    @Schema(description = "Автор статьи", example = "Иван Иванов")
    private String author;

    @Schema(description = "Дата публикации (UTC)", example = "2026-11-14T10:00:00Z")
    private Instant publishedAt;
}
