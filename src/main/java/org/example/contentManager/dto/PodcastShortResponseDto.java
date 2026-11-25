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
@Schema(description = "Краткие данные подкаста (без списка эпизодов)")
public class PodcastShortResponseDto {

    @Schema(description = "Идентификатор", example = "1")
    private Long id;

    @Schema(description = "Название подкаста", example = "Some podcast")
    private String title;
}
