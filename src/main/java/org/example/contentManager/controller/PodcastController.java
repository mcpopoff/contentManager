package org.example.contentManager.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.dto.PodcastResponseDto;
import org.example.contentManager.service.EpisodeService;
import org.example.contentManager.service.PodcastService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/podcasts")
@RequiredArgsConstructor
@Tag(name = "Подкасты", description = "Управление подкастами и их эпизодами")
public class PodcastController {

    private final PodcastService podcastService;
    private final EpisodeService episodeService;

    @Operation(summary = "Получить список всех подкастов")
    @ApiResponse(responseCode = "200", description = "Список подкастов успешно получен",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = PodcastResponseDto.class))))
    @GetMapping
    public ResponseEntity<List<PodcastResponseDto>> getAllPodcasts() {
        return ResponseEntity.ok(podcastService.getAllPodcasts());
    }

    @Operation(summary = "Получить подкаст по идентификатору (включая список эпизодов)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подкаст найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<PodcastResponseDto> getPodcastById(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(podcastService.getPodcastById(id));
    }

    @Operation(summary = "Создать новый подкаст")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Подкаст успешно создан",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping
    public ResponseEntity<PodcastResponseDto> createPodcast(@Valid @RequestBody PodcastRequestDto dto) {
        PodcastResponseDto created = podcastService.createPodcast(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Обновить подкаст")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подкаст успешно обновлен",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<PodcastResponseDto> updatePodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id,
            @Valid @RequestBody PodcastRequestDto dto) {
        return ResponseEntity.ok(podcastService.updatePodcast(id, dto));
    }

    @Operation(summary = "Удалить подкаст (каскадно удаляет все связанные эпизоды)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Подкаст успешно удален"),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id) {
        podcastService.deletePodcast(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Получить список эпизодов конкретного подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список эпизодов успешно получен",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = EpisodeResponseDto.class)))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{podcastId}/episodes")
    public ResponseEntity<List<EpisodeResponseDto>> getEpisodesByPodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long podcastId) {
        return ResponseEntity.ok(episodeService.getEpisodesByPodcastId(podcastId));
    }

    @Operation(summary = "Добавить новый эпизод в подкаст")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Эпизод успешно создан",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = EpisodeResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping("/{podcastId}/episodes")
    public ResponseEntity<EpisodeResponseDto> createEpisode(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long podcastId,
            @Valid @RequestBody EpisodeRequestDto dto) {
        EpisodeResponseDto created = episodeService.createEpisode(podcastId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
