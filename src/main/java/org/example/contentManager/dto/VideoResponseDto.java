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
@Schema(description = "Данные видео")
public class VideoResponseDto {

    @Schema(description = "Идентификатор", example = "1")
    private Long id;

    @Schema(description = "Заголовок", example = "Some title")
    private String title;

    @Schema(description = "Ссылка на видео", example = "https://example.com/videos/sample.mp4")
    private String url;

    @Schema(description = "Длительность в секундах", example = "3600")
    private Integer durationSeconds;
}
