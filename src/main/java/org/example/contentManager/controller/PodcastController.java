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
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.dto.PodcastResponseDto;
import org.example.contentManager.dto.PodcastShortResponseDto;
import org.example.contentManager.dto.PodcastUpdateRequestDto;
import org.example.contentManager.service.EpisodeService;
import org.example.contentManager.service.PodcastService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/podcasts")
@RequiredArgsConstructor
@Tag(name = "Подкасты и эпизоды", description = "Методы для работы с подкастами и их эпизодами")
public class PodcastController {

    private final PodcastService podcastService;
    private final EpisodeService episodeService;

    @Operation(summary = "Получение списка с эпизодами")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успех",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PodcastResponseDto.class)))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping
    public ResponseEntity<List<PodcastResponseDto>> getAllPodcasts() {
        log.info("GET /api/v1/podcasts");
        return ResponseEntity.ok(podcastService.getAllPodcasts());
    }

    @Operation(summary = "Получение списка без эпизодов")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успех",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PodcastShortResponseDto.class)))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/short")
    public ResponseEntity<List<PodcastShortResponseDto>> getAllPodcastsWithoutEpisodes() {
        log.info("GET /api/v1/podcasts/short");
        return ResponseEntity.ok(podcastService.getAllPodcastsWithoutEpisodes());
    }

    @Operation(summary = "Получение с эпизодами по ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подкаст найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<PodcastResponseDto> getPodcastById(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id) {
        log.info("GET /api/v1/podcasts/{}", id);
        return ResponseEntity.ok(podcastService.getPodcastById(id));
    }

    @Operation(summary = "Получение без эпизодов по ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подкаст найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastShortResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}/short")
    public ResponseEntity<PodcastShortResponseDto> getPodcastWithoutEpisodesById(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id) {
        log.info("GET /api/v1/podcasts/{}/short", id);
        return ResponseEntity.ok(podcastService.getPodcastWithoutEpisodesById(id));
    }

    @Operation(summary = "Создание")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Подкаст успешно создан",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping
    public ResponseEntity<PodcastResponseDto> createPodcast(@Valid @RequestBody PodcastRequestDto dto) {
        log.info("POST /api/v1/podcasts");
        PodcastResponseDto created = podcastService.createPodcast(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Изменение")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подкаст успешно обновлен",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PatchMapping("/{id}")
    public ResponseEntity<PodcastResponseDto> updatePodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id,
            @Valid @RequestBody PodcastUpdateRequestDto dto) {
        log.info("PATCH /api/v1/podcasts/{}", id);
        return ResponseEntity.ok(podcastService.updatePodcast(id, dto));
    }

    @Operation(summary = "Удаление подкаста с эпизодами")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Подкаст удален (или уже отсутствовал)"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id) {
        log.info("DELETE /api/v1/podcasts/{}", id);
        podcastService.deletePodcast(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Получение списка эпизодов подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успех",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = EpisodeResponseDto.class)))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{podcastId}/episodes")
    public ResponseEntity<List<EpisodeResponseDto>> getEpisodesByPodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long podcastId) {
        log.info("GET /api/v1/podcasts/{}/episodes", podcastId);
        return ResponseEntity.ok(episodeService.getEpisodesByPodcastId(podcastId));
    }

    @Operation(summary = "Создание эпизода подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Эпизод успешно создан",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = EpisodeResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping("/{podcastId}/episodes")
    public ResponseEntity<EpisodeResponseDto> createEpisode(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long podcastId,
            @Valid @RequestBody EpisodeRequestDto dto) {
        log.info("POST /api/v1/podcasts/{}/episodes", podcastId);
        EpisodeResponseDto created = episodeService.createEpisode(podcastId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
