package org.example.contentManager.service;

import org.example.contentManager.dto.CommentReplyRequestDto;
import org.example.contentManager.dto.CommentRequestDto;
import org.example.contentManager.dto.CommentResponseDto;
import org.example.contentManager.entity.Comment;
import org.example.contentManager.exception.ResourceNotFoundException;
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

    private Comment rootComment;
    private Comment replyComment;

    @BeforeEach
    void setUp() {
        rootComment = Comment.builder()
                .id("c1")
                .contentId(1L)
                .contentType("ARTICLE")
                .author("Алексей")
                .text("Отличная статья!")
                .parentCommentId(null)
                .createdAt(Instant.parse("2026-11-14T10:00:00Z"))
                .metadata(Map.of("rating", 5, "device", "web"))
                .build();

        replyComment = Comment.builder()
                .id("c2")
                .contentId(1L)
                .contentType("ARTICLE")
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
                .contentId(1L)
                .contentType("ARTICLE")
                .author("Алексей")
                .text("Отличная статья!")
                .metadata(Map.of("device", "web"))
                .build();

        when(commentRepository.save(any(Comment.class))).thenReturn(rootComment);

        CommentResponseDto result = commentService.createComment(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("c1");
        assertThat(result.getContentId()).isEqualTo(1L);
        assertThat(result.getAuthor()).isEqualTo("Алексей");
        assertThat(result.getMetadata()).containsEntry("device", "web");
        verify(commentRepository).save(any(Comment.class));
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
        when(commentRepository.save(any(Comment.class))).thenReturn(replyComment);

        CommentResponseDto result = commentService.addReply("c1", replyDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("c2");
        assertThat(result.getParentCommentId()).isEqualTo("c1");
        verify(commentRepository).save(any(Comment.class));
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
        when(commentRepository.findAllByContentIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(rootComment, replyComment));

        List<CommentResponseDto> tree = commentService.getCommentTree(1L);

        assertThat(tree).hasSize(1);
        CommentResponseDto root = tree.get(0);
        assertThat(root.getId()).isEqualTo("c1");
        assertThat(root.getReplies()).hasSize(1);
        assertThat(root.getReplies().get(0).getId()).isEqualTo("c2");
    }

    @Test
    @DisplayName("Получение комментария по ID с ответами: возвращает комментарий со всеми вложенными ответами")
    void getCommentWithReplies_whenFound_returnsCommentWithNestedReplies() {
        when(commentRepository.findById("c1")).thenReturn(Optional.of(rootComment));
        when(commentRepository.findAllByContentIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(rootComment, replyComment));

        CommentResponseDto result = commentService.getCommentWithReplies("c1");

        assertThat(result.getId()).isEqualTo("c1");
        assertThat(result.getReplies()).hasSize(1);
        assertThat(result.getReplies().get(0).getId()).isEqualTo("c2");
    }

    @Test
    @DisplayName("Получение комментария по ID с ответами: ошибка если комментарий не найден")
    void getCommentWithReplies_whenNotFound_throwsException() {
        when(commentRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.getCommentWithReplies("unknown"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Комментарий с id unknown не найден");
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
