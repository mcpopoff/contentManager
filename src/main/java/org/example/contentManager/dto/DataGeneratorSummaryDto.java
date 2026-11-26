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
@Schema(description = "Сводка о генерации или очистке тестовых данных")
public class DataGeneratorSummaryDto {

    @Schema(description = "Сообщение", example = "тестовые данные успешно сгенерированы")
    private String message;

    @Schema(description = "Количество статей", example = "10")
    private Integer articlesCount;

    @Schema(description = "Количество видео", example = "10")
    private Integer videosCount;

    @Schema(description = "Количество подкастов", example = "10")
    private Integer podcastsCount;

    @Schema(description = "Количество эпизодов", example = "50")
    private Integer episodesCount;

    @Schema(description = "Количество комментариев", example = "20")
    private Integer commentsCount;
}
