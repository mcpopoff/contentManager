package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Формат ответа при ошибке")
public class ErrorResponseDto {

    @Schema(description = "Время возникновения ошибки", example = "2037-01-01T12:00:00Z")
    private Instant timestamp;

    @Schema(description = "HTTP статус код", example = "404")
    private int status;

    @Schema(description = "Описание статуса", example = "Not Found")
    private String error;

    @Schema(description = "Сообщение об ошибке", example = "Статья с id 123 не найдена")
    private String message;

    @Schema(description = "Путь запроса", example = "/api/v1/articles/123")
    private String path;

    @Schema(description = "Детали ошибок валидации (при наличии)")
    private List<String> details;
}
