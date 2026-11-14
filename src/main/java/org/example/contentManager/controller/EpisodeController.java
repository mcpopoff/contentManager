package org.example.contentManager.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.example.contentManager.dto.UpsertResult;
import org.example.contentManager.service.EpisodeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/episodes")
@RequiredArgsConstructor
@Tag(name = "Эпизоды подкастов", description = "Управление отдельными эпизодами подкастов (CRUD, кэш в Redis, идемпотентные операции)")
public class EpisodeController {

    private final EpisodeService episodeService;

    @Operation(summary = "Получить эпизод по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Эпизод найден (кэшируется в Redis)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = EpisodeResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Эпизод не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<EpisodeResponseDto> getEpisodeById(
            @Parameter(description = "ID эпизода", example = "1") @PathVariable Long id) {
        log.info("REST запрос GET /api/v1/episodes/{}: получение эпизода", id);
        return ResponseEntity.ok(episodeService.getEpisodeById(id));
    }

    @Operation(summary = "Идемпотентное создание или обновление эпизода (PUT)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Эпизод успешно обновлен",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = EpisodeResponseDto.class))),
            @ApiResponse(responseCode = "201", description = "Эпизод успешно создан по указанному ID",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = EpisodeResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Указанный подкаст не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<EpisodeResponseDto> putEpisode(
            @Parameter(description = "ID эпизода", example = "1") @PathVariable Long id,
            @Valid @RequestBody EpisodeRequestDto dto) {
        log.info("REST запрос PUT /api/v1/episodes/{}: обновление/создание эпизода", id);
        UpsertResult<EpisodeResponseDto> result = episodeService.putEpisode(id, dto);
        HttpStatus status = result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.getData());
    }

    @Operation(summary = "Идемпотентное удаление эпизода")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Эпизод успешно удален (или уже отсутствовал)"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEpisode(
            @Parameter(description = "ID эпизода", example = "1") @PathVariable Long id) {
        log.info("REST запрос DELETE /api/v1/episodes/{}: удаление эпизода", id);
        episodeService.deleteEpisode(id);
        return ResponseEntity.noContent().build();
    }
}
