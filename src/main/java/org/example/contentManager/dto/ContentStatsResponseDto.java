package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Статистика просмотров материала")
public class ContentStatsResponseDto {

    @Schema(description = "Тип контента", example = "ARTICLE")
    private String contentType;

    @Schema(description = "Идентификатор материала", example = "1")
    private Long contentId;

    @Schema(description = "Количество просмотров за текущий час", example = "18")
    private Long hourlyViews;

    @Schema(description = "Общее количество просмотров за все время", example = "350")
    private Long totalViews;
}
