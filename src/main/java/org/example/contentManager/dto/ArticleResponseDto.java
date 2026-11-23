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

    @Schema(description = "Идентификатор", example = "1")
    private Long id;

    @Schema(description = "Заголовок", example = "Some title")
    private String title;

    @Schema(description = "Текст", example = "Some description")
    private String content;

    @Schema(description = "Автор", example = "John Silver")
    private String author;

    @Schema(description = "Дата публикации", example = "2037-01-01T10:00:00Z")
    private Instant publishedAt;
}
