package org.example.contentManager.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.dto.StagingDataSummaryDto;
import org.example.contentManager.service.StagingDataService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/staging/data")
@RequiredArgsConstructor
@Profile({"staging", "dev", "test"})
@Tag(name = "Тестовые данные (Staging)", description = "Управление тестовыми данными для профиля staging: генерация и полная очистка")
public class StagingDataController {

    private final StagingDataService stagingDataService;

    @Operation(summary = "Наполнить БД тестовыми данными (10 статей, 10 видео, 10 подкастов с 2-7 эпизодами, комментарии и просмотры)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "База данных успешно наполнена тестовыми данными",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = StagingDataSummaryDto.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка генерации тестовых данных",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping("/seed")
    public ResponseEntity<StagingDataSummaryDto> seedData() {
        log.info("REST запрос POST /api/v1/staging/data/seed: генерация тестовых данных");
        return ResponseEntity.ok(stagingDataService.seedData());
    }

    @Operation(summary = "Полная очистка БД, MongoDB и кэшей")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "База данных успешно очищена",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = StagingDataSummaryDto.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка при очистке БД",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/clear")
    public ResponseEntity<StagingDataSummaryDto> clearData() {
        log.info("REST запрос DELETE /api/v1/staging/data/clear: полная очистка данных");
        return ResponseEntity.ok(stagingDataService.clearData());
    }

    @Operation(summary = "Полная очистка БД (POST-псевдоним для удобства тестирования через Swagger/Postman)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "База данных успешно очищена",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = StagingDataSummaryDto.class)))
    })
    @PostMapping("/clear")
    public ResponseEntity<StagingDataSummaryDto> clearDataPost() {
        log.info("REST запрос POST /api/v1/staging/data/clear: полная очистка данных");
        return ResponseEntity.ok(stagingDataService.clearData());
    }
}
