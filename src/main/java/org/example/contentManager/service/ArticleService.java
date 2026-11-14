package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.dto.ArticleResponseDto;
import org.example.contentManager.dto.UpsertResult;
import org.example.contentManager.entity.Article;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.CommentRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;

    @Transactional(readOnly = true)
    public List<ArticleResponseDto> getAllArticles() {
        log.debug("Запрос списка всех статей");
        return articleRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "articles", key = "#id")
    public ArticleResponseDto getArticleById(Long id) {
        log.debug("Запрос статьи по id={}", id);
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Статья с id " + id + " не найдена"));

        // Учет просмотра в Redis (асинхронно / защищено от сбоев)
        try {
            contentStatsService.recordView("ARTICLE", id);
        } catch (Exception e) {
            log.warn("Не удалось записать просмотр в Redis для статьи id={}: {}", id, e.getMessage());
        }

        return mapToResponse(article);
    }

    @Transactional
    public ArticleResponseDto createArticle(ArticleRequestDto dto) {
        log.info("Создание новой статьи: заголовок='{}', автор='{}'", dto.getTitle(), dto.getAuthor());
        Article article = Article.builder()
                .title(dto.getTitle().trim())
                .content(dto.getContent().trim())
                .author(dto.getAuthor().trim())
                .publishedAt(dto.getPublishedAt())
                .build();
        return mapToResponse(articleRepository.save(article));
    }

    @Transactional
    @CacheEvict(value = "articles", key = "#id")
    public UpsertResult<ArticleResponseDto> putArticle(Long id, ArticleRequestDto dto) {
        log.info("Идемпотентное сохранение (PUT) статьи с id={}", id);
        Optional<Article> existingOpt = articleRepository.findById(id);

        if (existingOpt.isPresent()) {
            Article article = existingOpt.get();
            article.setTitle(dto.getTitle().trim());
            article.setContent(dto.getContent().trim());
            article.setAuthor(dto.getAuthor().trim());
            article.setPublishedAt(dto.getPublishedAt());
            Article updated = articleRepository.save(article);
            return new UpsertResult<>(mapToResponse(updated), false);
        } else {
            // Создание ресурса по соглашению PUT (upsert с заданным ID)
            articleRepository.upsertWithId(id, dto.getTitle().trim(), dto.getContent().trim(),
                    dto.getAuthor().trim(), dto.getPublishedAt());
            Article created = articleRepository.findById(id)
                    .orElseThrow(() -> new IllegalStateException("Не удалось получить созданную статью id=" + id));
            return new UpsertResult<>(mapToResponse(created), true);
        }
    }

    @Transactional
    @CacheEvict(value = "articles", key = "#id")
    public void deleteArticle(Long id) {
        log.info("Идемпотентное удаление статьи id={}", id);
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
