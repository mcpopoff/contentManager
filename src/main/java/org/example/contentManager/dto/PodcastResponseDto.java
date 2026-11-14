package org.example.contentManager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Данные подкаста")
public class PodcastResponseDto {

    @Schema(description = "Идентификатор подкаста", example = "1")
    private Long id;

    @Schema(description = "Название подкаста", example = "IT Разговоры")
    private String title;

    @Schema(description = "Список эпизодов")
    @Builder.Default
    private List<EpisodeResponseDto> episodes = new ArrayList<>();
}
