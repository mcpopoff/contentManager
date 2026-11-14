package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Запрос на добавление вложенного ответа на комментарий")
public class CommentReplyRequestDto {

    @NotBlank(message = "Имя автора обязательно")
    @Size(max = 255, message = "Имя автора не должно превышать 255 символов")
    @Schema(description = "Автор ответа", example = "Мария")
    private String author;

    @NotBlank(message = "Текст ответа обязателен")
    @Size(max = 2000, message = "Текст ответа не должен превышать 2000 символов")
    @Schema(description = "Текст ответа", example = "Полностью согласна с вами!")
    private String text;

    @Schema(description = "Гибкие метаданные (device, reactions, tags и др.)", example = "{\"device\": \"desktop\"}")
    private Map<String, Object> metadata;
}
