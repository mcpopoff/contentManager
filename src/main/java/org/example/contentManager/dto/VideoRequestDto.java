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
@Schema(description = "Запрос на создание или обновление видео")
public class VideoRequestDto {

    @NotBlank(message = "Заголовок видео обязателен")
    @Size(max = 255, message = "Заголовок не должен превышать 255 символов")
    @Schema(description = "Заголовок видео", example = "Разбор архитектуры микросервисов")
    private String title;

    @NotBlank(message = "URL видео обязателен")
    @Size(max = 1024, message = "URL не должен превышать 1024 символов")
    @Schema(description = "Ссылка на видео", example = "https://example.com/videos/architecture.mp4")
    private String url;

    @NotNull(message = "Длительность обязательна")
    @Positive(message = "Длительность должна быть положительным числом")
    @Schema(description = "Длительность в секундах", example = "3600")
    private Integer durationSeconds;
}
