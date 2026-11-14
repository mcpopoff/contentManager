package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Запрос на фиксацию просмотра материала")
public class RecordViewRequestDto {

    @NotBlank(message = "Тип контента обязателен")
    @Schema(description = "Тип контента (ARTICLE, VIDEO, PODCAST, EPISODE)", example = "ARTICLE")
    private String contentType;

    @NotNull(message = "ID контента обязателен")
    @Positive(message = "ID контента должен быть положительным числом")
    @Schema(description = "Идентификатор материала", example = "1")
    private Long contentId;
}
