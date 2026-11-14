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
import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.dto.ArticleResponseDto;
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.dto.UpsertResult;
import org.example.contentManager.service.ArticleService;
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
@RequestMapping("/api/v1/articles")
@RequiredArgsConstructor
@Tag(name = "Статьи", description = "Управление статьями медиапортала (CRUD, кэш в Redis, идемпотентные операции)")
public class ArticleController {

    private final ArticleService articleService;

    @Operation(summary = "Получить список всех статей")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список статей успешно получен",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ArticleResponseDto.class)))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping
    public ResponseEntity<List<ArticleResponseDto>> getAllArticles() {
        log.info("REST запрос GET /api/v1/articles: получение всех статей");
        return ResponseEntity.ok(articleService.getAllArticles());
    }

    @Operation(summary = "Получить статью по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Статья найдена (кэшируется в Redis)",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ArticleResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Статья не найдена",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<ArticleResponseDto> getArticleById(
            @Parameter(description = "ID статьи", example = "1") @PathVariable Long id) {
        log.info("REST запрос GET /api/v1/articles/{}: получение статьи", id);
        return ResponseEntity.ok(articleService.getArticleById(id));
    }

    @Operation(summary = "Создать новую статью")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Статья успешно создана",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ArticleResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping
    public ResponseEntity<ArticleResponseDto> createArticle(@Valid @RequestBody ArticleRequestDto dto) {
        log.info("REST запрос POST /api/v1/articles: создание статьи '{}'", dto.getTitle());
        ArticleResponseDto created = articleService.createArticle(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Идемпотентное создание или обновление статьи (PUT)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Статья успешно обновлена",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ArticleResponseDto.class))),
            @ApiResponse(responseCode = "201", description = "Статья успешно создана по указанному ID",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ArticleResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<ArticleResponseDto> putArticle(
            @Parameter(description = "ID статьи", example = "1") @PathVariable Long id,
            @Valid @RequestBody ArticleRequestDto dto) {
        log.info("REST запрос PUT /api/v1/articles/{}: идемпотентное обновление/создание", id);
        UpsertResult<ArticleResponseDto> result = articleService.putArticle(id, dto);
        HttpStatus status = result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.getData());
    }

    @Operation(summary = "Идемпотентное удаление статьи")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Статья удалена (или уже отсутствовала)"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteArticle(
            @Parameter(description = "ID статьи", example = "1") @PathVariable Long id) {
        log.info("REST запрос DELETE /api/v1/articles/{}: удаление статьи", id);
        articleService.deleteArticle(id);
        return ResponseEntity.noContent().build();
    }
}
