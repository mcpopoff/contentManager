package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Запрос на создание или обновление эпизода подкаста")
public class EpisodeRequestDto {

    @Schema(description = "ID подкаста (опционально, требуется при создании нового эпизода через PUT по ID)", example = "1")
    private Long podcastId;

    @NotNull(message = "Номер эпизода обязателен")
    @Positive(message = "Номер эпизода должен быть положительным числом")
    @Schema(description = "Номер выпуска", example = "1")
    private Integer episodeNumber;

    @NotBlank(message = "Заголовок эпизода обязателен")
    @Size(max = 255, message = "Заголовок не должен превышать 255 символов")
    @Schema(description = "Название эпизода", example = "Выпуск 1. Карьера в IT")
    private String title;

    @NotBlank(message = "URL аудиофайла обязателен")
    @Size(max = 1024, message = "URL не должен превышать 1024 символов")
    @Schema(description = "Ссылка на аудиозапись", example = "https://example.com/audio/ep1.mp3")
    private String audioUrl;

    @NotNull(message = "Длительность обязательна")
    @Positive(message = "Длительность должна быть положительным числом")
    @Schema(description = "Длительность в секундах", example = "2400")
    private Integer durationSeconds;
}
