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
@Tag(name = "Комментарии (MongoDB)", description = "Управление комментариями и древовидными обсуждениями любого контента")
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "Создать корневой комментарий к материалу")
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
        log.info("REST запрос POST /api/v1/comments: contentType={} contentId={} author={}",
                dto.getContentType(), dto.getContentId(), dto.getAuthor());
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
        log.info("REST запрос POST /api/v1/comments/{}/replies: author={}", commentId, dto.getAuthor());
        CommentResponseDto reply = commentService.addReply(commentId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(reply);
    }

    @Operation(summary = "Получить дерево комментариев для выбранного контента")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Дерево комментариев успешно получено",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = CommentResponseDto.class)))),
            @ApiResponse(responseCode = "400", description = "Некорректный тип контента",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class))),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @GetMapping("/tree")
    public ResponseEntity<List<CommentResponseDto>> getCommentTree(
            @Parameter(description = "Тип контента (ARTICLE, VIDEO, PODCAST, EPISODE)", example = "ARTICLE")
            @RequestParam String contentType,
            @Parameter(description = "ID материала", example = "1")
            @RequestParam Long contentId) {
        log.info("REST запрос GET /api/v1/comments/tree: contentType={} contentId={}", contentType, contentId);
        return ResponseEntity.ok(commentService.getCommentTree(contentType, contentId));
    }

    @Operation(summary = "Получить комментарий по ID")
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
        log.info("REST запрос GET /api/v1/comments/{}", id);
        return ResponseEntity.ok(commentService.getCommentById(id));
    }

    @Operation(summary = "Удалить комментарий и все его вложенные ответы")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Комментарий успешно удален"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseDto.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(
            @Parameter(description = "ID комментария в MongoDB", example = "6644f123abc456def7890123")
            @PathVariable String id) {
        log.info("REST запрос DELETE /api/v1/comments/{}", id);
        commentService.deleteComment(id);
        return ResponseEntity.noContent().build();
    }
}
