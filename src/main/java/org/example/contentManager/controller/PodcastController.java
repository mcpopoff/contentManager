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
import org.example.contentManager.dto.UpsertResult;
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

@Slf4j
@RestController
@RequestMapping("/api/v1/podcasts")
@RequiredArgsConstructor
@Tag(name = "Подкасты", description = "Управление подкастами и их эпизодами (CRUD, кэш в Redis, идемпотентные операции)")
public class PodcastController {

    private final PodcastService podcastService;
    private final EpisodeService episodeService;

    @Operation(summary = "Получить список всех подкастов")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список подкастов успешно получен",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PodcastResponseDto.class)))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping
    public ResponseEntity<List<PodcastResponseDto>> getAllPodcasts() {
        log.info("REST запрос GET /api/v1/podcasts: получение всех подкастов");
        return ResponseEntity.ok(podcastService.getAllPodcasts());
    }

    @Operation(summary = "Получить подкаст с эпизодами по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подкаст найден (кэшируется в Redis)",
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
        log.info("REST запрос GET /api/v1/podcasts/{}: получение подкаста", id);
        return ResponseEntity.ok(podcastService.getPodcastById(id));
    }

    @Operation(summary = "Создать новый подкаст")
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
        log.info("REST запрос POST /api/v1/podcasts: создание подкаста '{}'", dto.getTitle());
        PodcastResponseDto created = podcastService.createPodcast(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Идемпотентное создание или обновление подкаста (PUT)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подкаст успешно обновлен",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "201", description = "Подкаст успешно создан по указанному ID",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PodcastResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<PodcastResponseDto> putPodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id,
            @Valid @RequestBody PodcastRequestDto dto) {
        log.info("REST запрос PUT /api/v1/podcasts/{}: обновление/создание подкаста", id);
        UpsertResult<PodcastResponseDto> result = podcastService.putPodcast(id, dto);
        HttpStatus status = result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.getData());
    }

    @Operation(summary = "Идемпотентное удаление подкаста и связанных эпизодов")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Подкаст успешно удален (или уже отсутствовал)"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePodcast(
            @Parameter(description = "ID подкаста", example = "1") @PathVariable Long id) {
        log.info("REST запрос DELETE /api/v1/podcasts/{}: удаление подкаста", id);
        podcastService.deletePodcast(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Получить все эпизоды указанного подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список эпизодов успешно получен",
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
        log.info("REST запрос GET /api/v1/podcasts/{}/episodes", podcastId);
        return ResponseEntity.ok(episodeService.getEpisodesByPodcastId(podcastId));
    }

    @Operation(summary = "Добавить новый эпизод в подкаст")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Эпизод успешно добавлен в подкаст",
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
        log.info("REST запрос POST /api/v1/podcasts/{}/episodes: создание эпизода '{}'", podcastId, dto.getTitle());
        EpisodeResponseDto created = episodeService.createEpisode(podcastId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
