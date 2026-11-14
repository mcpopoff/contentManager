package org.example.contentManager.service;

import org.example.contentManager.dto.CommentReplyRequestDto;
import org.example.contentManager.dto.CommentRequestDto;
import org.example.contentManager.dto.CommentResponseDto;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.mongo.CommentDocument;
import org.example.contentManager.repository.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @InjectMocks
    private CommentService commentService;

    private CommentDocument rootComment;
    private CommentDocument replyComment;

    @BeforeEach
    void setUp() {
        rootComment = CommentDocument.builder()
                .id("c1")
                .contentType("ARTICLE")
                .contentId(1L)
                .author("Алексей")
                .text("Отличная статья!")
                .parentCommentId(null)
                .createdAt(Instant.parse("2026-11-14T10:00:00Z"))
                .metadata(Map.of("rating", 5, "device", "web"))
                .build();

        replyComment = CommentDocument.builder()
                .id("c2")
                .contentType("ARTICLE")
                .contentId(1L)
                .author("Иван")
                .text("Согласен с комментарием")
                .parentCommentId("c1")
                .createdAt(Instant.parse("2026-11-14T10:30:00Z"))
                .metadata(Map.of("device", "mobile"))
                .build();
    }

    @Test
    @DisplayName("Создание корневого комментария: сохранение в MongoDB и возврат DTO")
    void createComment_validDto_savesAndReturnsDto() {
        CommentRequestDto requestDto = CommentRequestDto.builder()
                .contentType("ARTICLE")
                .contentId(1L)
                .author("Алексей")
                .text("Отличная статья!")
                .metadata(Map.of("device", "web"))
                .build();

        when(commentRepository.save(any(CommentDocument.class))).thenReturn(rootComment);

        CommentResponseDto result = commentService.createComment(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("c1");
        assertThat(result.getAuthor()).isEqualTo("Алексей");
        assertThat(result.getMetadata()).containsEntry("device", "web");
        verify(commentRepository).save(any(CommentDocument.class));
    }

    @Test
    @DisplayName("Добавление вложенного ответа: привязка к родительскому комментарию")
    void addReply_whenParentExists_savesReply() {
        CommentReplyRequestDto replyDto = CommentReplyRequestDto.builder()
                .author("Иван")
                .text("Согласен с комментарием")
                .metadata(Map.of("device", "mobile"))
                .build();

        when(commentRepository.findById("c1")).thenReturn(Optional.of(rootComment));
        when(commentRepository.save(any(CommentDocument.class))).thenReturn(replyComment);

        CommentResponseDto result = commentService.addReply("c1", replyDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("c2");
        assertThat(result.getParentCommentId()).isEqualTo("c1");
        verify(commentRepository).save(any(CommentDocument.class));
    }

    @Test
    @DisplayName("Добавление вложенного ответа: ошибка если родительский комментарий не найден")
    void addReply_whenParentNotFound_throwsException() {
        CommentReplyRequestDto replyDto = CommentReplyRequestDto.builder()
                .author("Иван")
                .text("Текст")
                .build();

        when(commentRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.addReply("unknown", replyDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Родительский комментарий с id unknown не найден");
    }

    @Test
    @DisplayName("Получение дерева комментариев: сборка иерархии с вложенными ответами")
    void getCommentTree_buildsNestedHierarchy() {
        when(commentRepository.findAllByContentTypeAndContentIdOrderByCreatedAtAsc("ARTICLE", 1L))
                .thenReturn(List.of(rootComment, replyComment));

        List<CommentResponseDto> tree = commentService.getCommentTree("ARTICLE", 1L);

        assertThat(tree).hasSize(1);
        CommentResponseDto root = tree.get(0);
        assertThat(root.getId()).isEqualTo("c1");
        assertThat(root.getReplies()).hasSize(1);
        assertThat(root.getReplies().get(0).getId()).isEqualTo("c2");
    }

    @Test
    @DisplayName("Удаление комментария: рекурсивное удаление ответов")
    void deleteComment_deletesRecursively() {
        when(commentRepository.existsById("c1")).thenReturn(true);
        when(commentRepository.findAllByParentCommentId("c1")).thenReturn(List.of(replyComment));
        when(commentRepository.findAllByParentCommentId("c2")).thenReturn(Collections.emptyList());

        commentService.deleteComment("c1");

        verify(commentRepository).deleteById("c2");
        verify(commentRepository).deleteById("c1");
    }
}
