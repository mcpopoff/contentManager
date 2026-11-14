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
import org.example.contentManager.dto.ContentStatsResponseDto;
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.dto.PopularContentDto;
import org.example.contentManager.dto.RecordViewRequestDto;
import org.example.contentManager.service.ContentStatsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
@Tag(name = "Статистика и популярное (Redis)", description = "Сбор статистики просмотров и расчет рейтинга популярности через Redis Sorted Sets")
public class StatsController {

    private final ContentStatsService contentStatsService;

    @Operation(summary = "Зафиксировать просмотр контента")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Просмотр успешно зафиксирован",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ContentStatsResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping("/views")
    public ResponseEntity<ContentStatsResponseDto> recordView(@Valid @RequestBody RecordViewRequestDto dto) {
        log.info("REST запрос POST /api/v1/stats/views: contentType={} contentId={}", dto.getContentType(), dto.getContentId());
        contentStatsService.recordView(dto.getContentType(), dto.getContentId());
        ContentStatsResponseDto stats = contentStatsService.getViewStats(dto.getContentType(), dto.getContentId());
        return ResponseEntity.ok(stats);
    }

    @Operation(summary = "Получить рейтинг популярного контента (топ-10 за час или за все время)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Рейтинг успешно сформирован",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PopularContentDto.class)))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/popular")
    public ResponseEntity<List<PopularContentDto>> getPopular(
            @Parameter(description = "Максимальное количество элементов в топе (по умолчанию 10)", example = "10")
            @RequestParam(defaultValue = "10") int limit,
            @Parameter(description = "Временное окно ('hour' для топа за час, 'total' за все время)", example = "hour")
            @RequestParam(defaultValue = "hour") String window) {
        log.info("REST запрос GET /api/v1/stats/popular: limit={} window={}", limit, window);
        return ResponseEntity.ok(contentStatsService.getPopularContent(limit, window));
    }

    @Operation(summary = "Получить статистику просмотров конкретного материала")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Статистика успешно получена",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ContentStatsResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Недопустимый тип контента",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/views/{contentType}/{contentId}")
    public ResponseEntity<ContentStatsResponseDto> getViewStats(
            @Parameter(description = "Тип контента (ARTICLE, VIDEO, PODCAST, EPISODE)", example = "ARTICLE")
            @PathVariable String contentType,
            @Parameter(description = "Идентификатор материала", example = "1")
            @PathVariable Long contentId) {
        log.info("REST запрос GET /api/v1/stats/views/{}/{}", contentType, contentId);
        return ResponseEntity.ok(contentStatsService.getViewStats(contentType, contentId));
    }
}
