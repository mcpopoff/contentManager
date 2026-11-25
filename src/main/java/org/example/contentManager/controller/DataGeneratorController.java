package org.example.contentManager.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.DataGeneratorSummaryDto;
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.service.DataGeneratorService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/data-generator")
@RequiredArgsConstructor
@Profile("staging")
@Tag(name = "Тестовый контроллер данных", description = "Генерация и очистка тестовых данных (профиль staging)")
public class DataGeneratorController {

    private final DataGeneratorService dataGeneratorService;

    @Operation(summary = "Генерация данных в БД")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успех",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DataGeneratorSummaryDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping
    public ResponseEntity<DataGeneratorSummaryDto> seedData() {
        log.info("POST /api/v1/data-generator");
        return ResponseEntity.ok(dataGeneratorService.seedData());
    }

    @Operation(summary = "Очистка БД и Redis")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успех",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DataGeneratorSummaryDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping
    public ResponseEntity<DataGeneratorSummaryDto> clearDataDelete() {
        log.info("DELETE /api/v1/data-generator");
        return ResponseEntity.ok(dataGeneratorService.clearData());
    }
}
