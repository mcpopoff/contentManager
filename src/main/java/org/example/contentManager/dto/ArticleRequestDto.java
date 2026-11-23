package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Запрос на добавление или обновление статьи")
public class ArticleRequestDto {

    @NotBlank(message = "Заголовок статьи обязателен")
    @Size(max = 255, message = "Заголовок не должен превышать 255 символов")
    @Schema(description = "Заголовок", example = "Some title")
    private String title;

    @NotBlank(message = "Текст статьи обязателен")
    @Schema(description = "Текст", example = "Some description")
    private String content;

    @NotBlank(message = "Автор обязателен")
    @Size(max = 255, message = "Имя автора не должно превышать 255 символов")
    @Schema(description = "Автор", example = "John Silver")
    private String author;
}
