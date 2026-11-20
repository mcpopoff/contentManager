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

    @Schema(description = "Сообщение о статусе операции", example = "Тестовые данные успешно сгенерированы")
    private String message;

    @Schema(description = "Количество созданных статей", example = "10")
    private Integer articlesCount;

    @Schema(description = "Количество созданных видео", example = "10")
    private Integer videosCount;

    @Schema(description = "Количество созданных подкастов", example = "10")
    private Integer podcastsCount;

    @Schema(description = "Количество созданных эпизодов", example = "45")
    private Integer episodesCount;

    @Schema(description = "Количество созданных комментариев в MongoDB", example = "20")
    private Integer commentsCount;
}
