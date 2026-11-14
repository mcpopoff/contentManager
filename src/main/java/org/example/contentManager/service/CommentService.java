package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.CommentReplyRequestDto;
import org.example.contentManager.dto.CommentRequestDto;
import org.example.contentManager.dto.CommentResponseDto;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.mongo.CommentDocument;
import org.example.contentManager.repository.CommentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentResponseDto createComment(CommentRequestDto dto) {
        String normalizedType = normalizeContentType(dto.getContentType());
        log.info("Создание комментария для типа={} id={} автор={}", normalizedType, dto.getContentId(), dto.getAuthor());

        CommentDocument document = CommentDocument.builder()
                .contentType(normalizedType)
                .contentId(dto.getContentId())
                .author(dto.getAuthor().trim())
                .text(dto.getText().trim())
                .parentCommentId(null)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .metadata(dto.getMetadata() != null ? new LinkedHashMap<>(dto.getMetadata()) : new LinkedHashMap<>())
                .build();

        CommentDocument saved = commentRepository.save(document);
        return mapToDto(saved);
    }

    public CommentResponseDto addReply(String commentId, CommentReplyRequestDto dto) {
        log.info("Добавление ответа к комментарию id={} автор={}", commentId, dto.getAuthor());
        CommentDocument parent = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Родительский комментарий с id " + commentId + " не найден"));

        CommentDocument reply = CommentDocument.builder()
                .contentType(parent.getContentType())
                .contentId(parent.getContentId())
                .author(dto.getAuthor().trim())
                .text(dto.getText().trim())
                .parentCommentId(parent.getId())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .metadata(dto.getMetadata() != null ? new LinkedHashMap<>(dto.getMetadata()) : new LinkedHashMap<>())
                .build();

        CommentDocument saved = commentRepository.save(reply);
        return mapToDto(saved);
    }

    public List<CommentResponseDto> getCommentTree(String contentType, Long contentId) {
        String normalizedType = normalizeContentType(contentType);
        log.info("Запрос дерева комментариев для типа={} id={}", normalizedType, contentId);

        List<CommentDocument> all = commentRepository.findAllByContentTypeAndContentIdOrderByCreatedAtAsc(normalizedType, contentId);
        if (all.isEmpty()) {
            return List.of();
        }

        Map<String, CommentResponseDto> dtoMap = new LinkedHashMap<>();
        for (CommentDocument doc : all) {
            dtoMap.put(doc.getId(), mapToDto(doc));
        }

        List<CommentResponseDto> rootComments = new ArrayList<>();
        for (CommentResponseDto dto : dtoMap.values()) {
            if (dto.getParentCommentId() == null) {
                rootComments.add(dto);
            } else {
                CommentResponseDto parent = dtoMap.get(dto.getParentCommentId());
                if (parent != null) {
                    parent.getReplies().add(dto);
                } else {
                    rootComments.add(dto);
                }
            }
        }

        return rootComments;
    }

    public CommentResponseDto getCommentById(String id) {
        return commentRepository.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new ResourceNotFoundException("Комментарий с id " + id + " не найден"));
    }

    public void deleteComment(String id) {
        log.info("Удаление комментария с id={}", id);
        if (commentRepository.existsById(id)) {
            deleteRecursively(id);
        }
    }

    private void deleteRecursively(String id) {
        List<CommentDocument> replies = commentRepository.findAllByParentCommentId(id);
        for (CommentDocument reply : replies) {
            deleteRecursively(reply.getId());
        }
        commentRepository.deleteById(id);
    }

    private String normalizeContentType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Тип контента не может быть пустым");
        }
        String upper = type.trim().toUpperCase(Locale.ROOT);
        if (!upper.equals("ARTICLE") && !upper.equals("VIDEO") && !upper.equals("PODCAST") && !upper.equals("EPISODE")) {
            throw new IllegalArgumentException("Недопустимый тип контента: " + type + ". Допустимые: ARTICLE, VIDEO, PODCAST, EPISODE");
        }
        return upper;
    }

    private CommentResponseDto mapToDto(CommentDocument doc) {
        return CommentResponseDto.builder()
                .id(doc.getId())
                .contentType(doc.getContentType())
                .contentId(doc.getContentId())
                .author(doc.getAuthor())
                .text(doc.getText())
                .parentCommentId(doc.getParentCommentId())
                .createdAt(doc.getCreatedAt())
                .metadata(doc.getMetadata())
                .replies(new ArrayList<>())
                .build();
    }
}
