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
@Schema(description = "Ответ с данными комментария и деревом вложенных ответов")
public class CommentResponseDto {

    @Schema(description = "MongoDB ObjectId комментария", example = "6644f123abc456def7890123")
    private String id;

    @Schema(description = "Идентификатор материала", example = "1")
    private Long contentId;

    @Schema(description = "Тип контента (опционально)", example = "ARTICLE")
    private String contentType;

    @Schema(description = "Автор комментария", example = "Алексей")
    private String author;

    @Schema(description = "Текст комментария", example = "Отличный материал!")
    private String text;

    @Schema(description = "ID родительского комментария (null для корневых)", example = "null")
    private String parentCommentId;

    @Schema(description = "Дата и время создания", example = "2026-11-14T12:00:00Z")
    private Instant createdAt;

    @Schema(description = "Гибкие метаданные (likes, tags, device и т.д.)")
    private Map<String, Object> metadata;

    @Schema(description = "Список вложенных ответов (дерево комментариев)")
    @Builder.Default
    private List<CommentResponseDto> replies = new ArrayList<>();
}
