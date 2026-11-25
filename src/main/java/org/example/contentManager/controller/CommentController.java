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
import org.example.contentManager.dto.CommentReplyRequestDto;
import org.example.contentManager.dto.CommentRequestDto;
import org.example.contentManager.dto.CommentResponseDto;
import org.example.contentManager.dto.ErrorResponseDto;
import org.example.contentManager.service.CommentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/comments")
@RequiredArgsConstructor
@Tag(name = "Комментарии", description = "Api-методы для работы с комментариями")
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "Добавить комментарий к материалу")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Комментарий успешно создан",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CommentResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping
    public ResponseEntity<CommentResponseDto> createComment(@Valid @RequestBody CommentRequestDto dto) {
        log.info("POST /api/v1/comments");
        CommentResponseDto created = commentService.createComment(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(summary = "Добавить вложенный ответ к существующему комментарию")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ответ успешно добавлен",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CommentResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Невалидные входные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Родительский комментарий не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @PostMapping("/{commentId}/replies")
    public ResponseEntity<CommentResponseDto> addReply(
            @Parameter(description = "ID родительского комментария", example = "6644f123abc456def7890123")
            @PathVariable String commentId,
            @Valid @RequestBody CommentReplyRequestDto dto) {
        log.info("POST /api/v1/comments/{}/replies", commentId);
        CommentResponseDto reply = commentService.addReply(commentId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(reply);
    }

    @Operation(summary = "Получить дерево комментариев для выбранного контента")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успех",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = CommentResponseDto.class)))),
            @ApiResponse(responseCode = "400", description = "Некорректный идентификатор",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/tree")
    public ResponseEntity<List<CommentResponseDto>> getCommentTree(
            @Parameter(description = "Идентификатор материала", example = "1")
            @RequestParam Long contentId,
            @Parameter(description = "Тип контента (опционально: ARTICLE, VIDEO, PODCAST, EPISODE)", example = "ARTICLE")
            @RequestParam(required = false) String contentType) {
        log.info("GET /api/v1/comments/tree");
        return ResponseEntity.ok(commentService.getCommentTree(contentId));
    }

    @Operation(summary = "Получить комментарий по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Комментарий найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CommentResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Комментарий не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<CommentResponseDto> getCommentById(
            @Parameter(description = "ID комментария в MongoDB", example = "6644f123abc456def7890123")
            @PathVariable String id) {
        log.info("GET /api/v1/comments/{}", id);
        return ResponseEntity.ok(commentService.getCommentById(id));
    }

    @Operation(summary = "Получить комментарий по идентификатору с вложенными ответами")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Комментарий найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CommentResponseDto.class))),
            @ApiResponse(responseCode = "404", description = "Комментарий не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/{id}/tree")
    public ResponseEntity<CommentResponseDto> getCommentWithReplies(
            @Parameter(description = "ID комментария в MongoDB", example = "6644f123abc456def7890123")
            @PathVariable String id) {
        log.info("GET /api/v1/comments/{}/tree", id);
        return ResponseEntity.ok(commentService.getCommentWithReplies(id));
    }

    @Operation(summary = "Удаление комментария")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Комментарий удален (или уже отсутствовал)"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(
            @Parameter(description = "ID комментария в MongoDB", example = "6644f123abc456def7890123")
            @PathVariable String id) {
        log.info("DELETE /api/v1/comments/{}", id);
        commentService.deleteComment(id);
        return ResponseEntity.noContent().build();
    }
}
