package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Данные комментария")
public class CommentResponseDto {

    @Schema(description = "Идентификатор", example = "6644f123abc456def7890123")
    private String id;

    @Schema(description = "Идентификатор материала", example = "1")
    private Long contentId;

    @Schema(description = "Тип контента", example = "ARTICLE")
    private String contentType;

    @Schema(description = "Автор", example = "John Silver")
    private String author;

    @Schema(description = "Текст", example = "Some comment")
    private String text;

    @Schema(description = "ID родительского комментария", example = "null")
    private String parentCommentId;

    @Schema(description = "Дата создания", example = "2037-01-01T12:00:00Z")
    private Instant createdAt;

    @Schema(description = "Метаданные")
    private Map<String, Object> metadata;

    @Schema(description = "Список вложенных ответов")
    @Builder.Default
    private List<CommentResponseDto> replies = new ArrayList<>();
}
