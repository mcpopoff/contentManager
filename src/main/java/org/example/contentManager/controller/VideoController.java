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
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.dto.UpsertResult;
import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.dto.VideoResponseDto;
import org.example.contentManager.service.VideoService;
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
@RequestMapping("/api/v1/videos")
@RequiredArgsConstructor
@Tag(name = "Видео", description = "Api-методы для работы с видео")
public class VideoController {

    private final VideoService videoService;

    @Operation(summary = "Получить список всех видео")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успех",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = VideoResponseDto.class)))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping
    public ResponseEntity<List<VideoResponseDto>> getAllVideos() {
        log.info("GET /api/v1/videos");
        return ResponseEntity.ok(videoService.getAllVideos());
    }

    @Operation(summary = "Получить видео по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Видео найдено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = VideoResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Видео не найдено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<VideoResponseDto> getVideoById(
            @Parameter(description = "ID видео", example = "1") @PathVariable Long id) {
        log.info("GET /api/v1/videos/{}", id);
        return ResponseEntity.ok(videoService.getVideoById(id));
    }

    @Operation(summary = "Добавить видео")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Видео успешно создано",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = VideoResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping
    public ResponseEntity<VideoResponseDto> createVideo(@Valid @RequestBody VideoRequestDto dto) {
        log.info("POST /api/v1/videos");
        VideoResponseDto created = videoService.createVideo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Обновление видео (Создание при отсутствии)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Видео успешно обновлено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = VideoResponseDto.class))),
            @ApiResponse(responseCode = "201", description = "Видео успешно создано по указанному ID",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = VideoResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<VideoResponseDto> putVideo(
            @Parameter(description = "ID видео", example = "1") @PathVariable Long id,
            @Valid @RequestBody VideoRequestDto dto) {
        log.info("PUT /api/v1/videos/{}", id);
        UpsertResult<VideoResponseDto> result = videoService.putVideo(id, dto);
        HttpStatus status = result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.getData());
    }

    @Operation(summary = "Удаление видео")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Видео удалено (или уже отсутствовало)"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVideo(
            @Parameter(description = "ID видео", example = "1") @PathVariable Long id) {
        log.info("DELETE /api/v1/videos/{}", id);
        videoService.deleteVideo(id);
        return ResponseEntity.noContent().build();
    }
}
