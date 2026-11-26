package org.example.contentManager.service;

import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.dto.ArticleResponseDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ContentStatsService contentStatsService;

    @InjectMocks
    private ArticleService articleService;

    private Article article;

    @BeforeEach
    void setUp() {
        article = Article.builder()
                .id(1L)
                .title("Тестовая статья")
                .content("Содержимое статьи")
                .author("Тестовый автор")
                .publishedAt(Instant.now())
                .build();
    }

    @Test
    void createArticle_savesAndReturnsDto() {
        ArticleRequestDto requestDto = ArticleRequestDto.builder()
                .title("Тестовая статья")
                .content("Содержимое статьи")
                .author("Тестовый автор")
                .build();

        when(articleRepository.save(any(Article.class))).thenReturn(article);

        ArticleResponseDto result = articleService.createArticle(requestDto);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Тестовая статья", result.getTitle());
        verify(articleRepository).save(any(Article.class));
    }

    @Test
    void getArticleById_whenFound_returnsDto() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));

        ArticleResponseDto result = articleService.getArticleById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(contentStatsService).recordView("ARTICLE", 1L);
    }

    @Test
    void getArticleById_whenNotFound_throwsException() {
        when(articleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> articleService.getArticleById(999L));
    }

    @Test
    void deleteArticle_whenFound_deletesArticleAndComments() {
        when(articleRepository.existsById(1L)).thenReturn(true);

        articleService.deleteArticle(1L);

        verify(articleRepository).deleteById(1L);
        verify(commentRepository).deleteAllByContentTypeAndContentId("ARTICLE", 1L);
    }
}
