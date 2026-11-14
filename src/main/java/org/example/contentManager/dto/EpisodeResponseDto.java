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
@Schema(description = "Данные эпизода подкаста")
public class EpisodeResponseDto {

    @Schema(description = "Идентификатор эпизода", example = "10")
    private Long id;

    @Schema(description = "Идентификатор подкаста", example = "1")
    private Long podcastId;

    @Schema(description = "Номер выпуска", example = "1")
    private Integer episodeNumber;

    @Schema(description = "Название эпизода", example = "Выпуск 1. Карьера в IT")
    private String title;

    @Schema(description = "Ссылка на аудиозапись", example = "https://example.com/audio/ep1.mp3")
    private String audioUrl;

    @Schema(description = "Длительность в секундах", example = "2400")
    private Integer durationSeconds;
}
