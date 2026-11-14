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
@Schema(description = "Элемент рейтинга популярного контента")
public class PopularContentDto {

    @Schema(description = "Тип контента (ARTICLE, VIDEO, PODCAST, EPISODE)", example = "ARTICLE")
    private String contentType;

    @Schema(description = "Идентификатор материала", example = "1")
    private Long contentId;

    @Schema(description = "Заголовок материала", example = "Введение в Spring Boot 4")
    private String title;

    @Schema(description = "Количество просмотров за выбранный период", example = "142")
    private Long views;
}
