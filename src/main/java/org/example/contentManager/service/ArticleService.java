package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.dto.ArticleResponseDto;
import org.example.contentManager.dto.ArticleUpdateRequestDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.CommentRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;

    @Transactional(readOnly = true)
    public List<ArticleResponseDto> getAllArticles() {
        return articleRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "articles", key = "#id")
    public ArticleResponseDto getArticleById(Long id) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Статья с id " + id + " не найдена"));
        try {
            contentStatsService.recordView("ARTICLE", id);
        } catch (Exception e) {
            log.warn("Не удалось закэшировать просмотр статьи id={}: {}", id, e.getMessage());
        }

        return mapToResponse(article);
    }

    @Transactional
    public ArticleResponseDto createArticle(ArticleRequestDto dto) {
        Article article = Article.builder()
                .title(dto.getTitle().trim())
                .content(dto.getContent().trim())
                .author(dto.getAuthor().trim())
                .publishedAt(Instant.now())
                .build();
        return mapToResponse(articleRepository.save(article));
    }

    @Transactional
    public ArticleResponseDto updateArticle(Long id, ArticleUpdateRequestDto dto) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Статья с id " + id + " не найдена"));

        if (dto.getTitle() != null) {
            if (dto.getTitle().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Заголовок статьи не должен быть пустым");
            }
            article.setTitle(dto.getTitle().trim());
        }
        if (dto.getContent() != null) {
            if (dto.getContent().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Текст статьи не должен быть пустым");
            }
            article.setContent(dto.getContent().trim());
        }
        if (dto.getAuthor() != null) {
            if (dto.getAuthor().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Автор статьи не должен быть пустым");
            }
            article.setAuthor(dto.getAuthor().trim());
        }

        return mapToResponse(articleRepository.save(article));
    }

    @Transactional
    @CacheEvict(value = "articles", key = "#id")
    public void deleteArticle(Long id) {
        if (articleRepository.existsById(id)) {
            articleRepository.deleteById(id);
            try {
                commentRepository.deleteAllByContentTypeAndContentId("ARTICLE", id);
            } catch (Exception e) {
                log.warn("Не удалось очистить комментарии для статьи id={}: {}", id, e.getMessage());
            }
        }
    }

    private ArticleResponseDto mapToResponse(Article article) {
        return ArticleResponseDto.builder()
                .id(article.getId())
                .title(article.getTitle())
                .content(article.getContent())
                .author(article.getAuthor())
                .publishedAt(article.getPublishedAt())
                .build();
    }
}
