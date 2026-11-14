package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.dto.ArticleResponseDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.ArticleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepository;

    @Transactional(readOnly = true)
    public List<ArticleResponseDto> getAllArticles() {
        return articleRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ArticleResponseDto getArticleById(Long id) {
        return articleRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Статья с id " + id + " не найдена"));
    }

    @Transactional
    public ArticleResponseDto createArticle(ArticleRequestDto dto) {
        Article article = Article.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .author(dto.getAuthor())
                .publishedAt(dto.getPublishedAt())
                .build();
        return mapToResponse(articleRepository.save(article));
    }

    @Transactional
    public ArticleResponseDto updateArticle(Long id, ArticleRequestDto dto) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Статья с id " + id + " не найдена"));

        article.setTitle(dto.getTitle());
        article.setContent(dto.getContent());
        article.setAuthor(dto.getAuthor());
        article.setPublishedAt(dto.getPublishedAt());

        return mapToResponse(articleRepository.save(article));
    }

    @Transactional
    public void deleteArticle(Long id) {
        if (!articleRepository.existsById(id)) {
            throw new ResourceNotFoundException("Статья с id " + id + " не найдена");
        }
        articleRepository.deleteById(id);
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
