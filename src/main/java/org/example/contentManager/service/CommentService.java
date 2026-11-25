package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.CommentReplyRequestDto;
import org.example.contentManager.dto.CommentRequestDto;
import org.example.contentManager.dto.CommentResponseDto;
import org.example.contentManager.entity.Comment;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentResponseDto createComment(CommentRequestDto dto) {
        log.info("Создание комментария для contentId={} автор={}", dto.getContentId(), dto.getAuthor());

        Comment comment = Comment.builder()
                .contentId(dto.getContentId())
                .contentType(dto.getContentType() != null ? dto.getContentType().trim() : null)
                .author(dto.getAuthor().trim())
                .text(dto.getText().trim())
                .parentCommentId(null)
                .createdAt(Instant.now())
                .metadata(dto.getMetadata() != null ? new LinkedHashMap<>(dto.getMetadata()) : new LinkedHashMap<>())
                .build();

        Comment saved = commentRepository.save(comment);
        return mapToDto(saved);
    }

    public CommentResponseDto addReply(String commentId, CommentReplyRequestDto dto) {
        log.info("Добавление ответа к комментарию id={} автор={}", commentId, dto.getAuthor());
        Comment parent = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Родительский комментарий с id " + commentId + " не найден"));

        Comment reply = Comment.builder()
                .contentId(parent.getContentId())
                .contentType(parent.getContentType())
                .author(dto.getAuthor().trim())
                .text(dto.getText().trim())
                .parentCommentId(parent.getId())
                .createdAt(Instant.now())
                .metadata(dto.getMetadata() != null ? new LinkedHashMap<>(dto.getMetadata()) : new LinkedHashMap<>())
                .build();

        Comment saved = commentRepository.save(reply);
        return mapToDto(saved);
    }

    public List<CommentResponseDto> getCommentTree(Long contentId) {
        log.info("Запрос дерева комментариев для contentId={}", contentId);

        List<Comment> all = commentRepository.findAllByContentIdOrderByCreatedAtAsc(contentId);
        if (all.isEmpty()) {
            return List.of();
        }

        Map<String, CommentResponseDto> dtoMap = buildDtoMapWithReplies(all);

        List<CommentResponseDto> rootComments = new ArrayList<>();
        for (CommentResponseDto dto : dtoMap.values()) {
            if (dto.getParentCommentId() == null || !dtoMap.containsKey(dto.getParentCommentId())) {
                rootComments.add(dto);
            }
        }

        return rootComments;
    }

    public CommentResponseDto getCommentById(String id) {
        return commentRepository.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new ResourceNotFoundException("Комментарий с id " + id + " не найден"));
    }

    public CommentResponseDto getCommentWithReplies(String id) {
        log.info("Запрос комментария с ответами для id={}", id);
        Comment target = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Комментарий с id " + id + " не найден"));

        List<Comment> all = commentRepository.findAllByContentIdOrderByCreatedAtAsc(target.getContentId());
        if (all.isEmpty()) {
            return mapToDto(target);
        }

        Map<String, CommentResponseDto> dtoMap = buildDtoMapWithReplies(all);
        return dtoMap.getOrDefault(id, mapToDto(target));
    }

    private Map<String, CommentResponseDto> buildDtoMapWithReplies(List<Comment> all) {
        Map<String, CommentResponseDto> dtoMap = new LinkedHashMap<>();
        for (Comment doc : all) {
            dtoMap.put(doc.getId(), mapToDto(doc));
        }

        for (CommentResponseDto dto : dtoMap.values()) {
            if (dto.getParentCommentId() != null) {
                CommentResponseDto parent = dtoMap.get(dto.getParentCommentId());
                if (parent != null) {
                    parent.getReplies().add(dto);
                }
            }
        }
        return dtoMap;
    }

    public void deleteComment(String id) {
        log.info("Удаление комментария с id={}", id);
        if (commentRepository.existsById(id)) {
            deleteRecursively(id);
        }
    }

    private void deleteRecursively(String id) {
        List<Comment> replies = commentRepository.findAllByParentCommentId(id);
        for (Comment reply : replies) {
            deleteRecursively(reply.getId());
        }
        commentRepository.deleteById(id);
    }

    private CommentResponseDto mapToDto(Comment doc) {
        return CommentResponseDto.builder()
                .id(doc.getId())
                .contentId(doc.getContentId())
                .contentType(doc.getContentType())
                .author(doc.getAuthor())
                .text(doc.getText())
                .parentCommentId(doc.getParentCommentId())
                .createdAt(doc.getCreatedAt())
                .metadata(doc.getMetadata())
                .replies(new ArrayList<>())
                .build();
    }
}
