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
import org.example.contentManager.dto.ErrorResponseDto;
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

@RestController
@RequestMapping("/api/v1/videos")
@RequiredArgsConstructor
@Tag(name = "Видео", description = "Управление видеоматериалами медиапортала")
public class VideoController {

    private final VideoService videoService;

    @Operation(summary = "Получить список всех видео")
    @ApiResponse(responseCode = "200", description = "Список успешно получен",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = VideoResponseDto.class))))
    @GetMapping
    public ResponseEntity<List<VideoResponseDto>> getAllVideos() {
        return ResponseEntity.ok(videoService.getAllVideos());
    }

    @Operation(summary = "Получить видео по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Видео найдено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = VideoResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Видео не найдено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<VideoResponseDto> getVideoById(
            @Parameter(description = "ID видео", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(videoService.getVideoById(id));
    }

    @Operation(summary = "Создать новое видео")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Видео успешно создано",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = VideoResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping
    public ResponseEntity<VideoResponseDto> createVideo(@Valid @RequestBody VideoRequestDto dto) {
        VideoResponseDto created = videoService.createVideo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Обновить видео")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Видео успешно обновлено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = VideoResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Видео не найдено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<VideoResponseDto> updateVideo(
            @Parameter(description = "ID видео", example = "1") @PathVariable Long id,
            @Valid @RequestBody VideoRequestDto dto) {
        return ResponseEntity.ok(videoService.updateVideo(id, dto));
    }

    @Operation(summary = "Удалить видео")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Видео успешно удалено"),
            @ApiResponse(responseCode = "404", description = "Видео не найдено",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVideo(
            @Parameter(description = "ID видео", example = "1") @PathVariable Long id) {
        videoService.deleteVideo(id);
        return ResponseEntity.noContent().build();
    }
}
