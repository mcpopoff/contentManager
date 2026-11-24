package org.example.contentManager.service;

import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.dto.ArticleResponseDto;
import org.example.contentManager.dto.ArticleUpdateRequestDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Модульные тесты ArticleService")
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
    private ArticleRequestDto requestDto;

    @BeforeEach
    void setUp() {
        article = Article.builder()
                .id(1L)
                .title("Тестовая статья")
                .content("Содержимое статьи")
                .author("Тестовый автор")
                .publishedAt(Instant.parse("2026-11-14T10:00:00Z"))
                .build();

        requestDto = ArticleRequestDto.builder()
                .title("Тестовая статья")
                .content("Содержимое статьи")
                .author("Тестовый автор")
                .build();
    }

    @Test
    @DisplayName("Получение всех статей: возвращает список DTO")
    void getAllArticles_returnsList() {
        when(articleRepository.findAll()).thenReturn(List.of(article));

        List<ArticleResponseDto> result = articleService.getAllArticles();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Тестовая статья");
        verify(articleRepository).findAll();
    }

    @Test
    @DisplayName("Получение статьи по ID: успешный возврат DTO и учет просмотра в Redis")
    void getArticleById_whenFound_returnsDto() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));

        ArticleResponseDto result = articleService.getArticleById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("Тестовая статья");
        verify(articleRepository).findById(1L);
        verify(contentStatsService).recordView("ARTICLE", 1L);
    }

    @Test
    @DisplayName("Получение статьи по ID: выброс исключения, если статья не найдена")
    void getArticleById_whenNotFound_throwsException() {
        when(articleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.getArticleById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Статья с id 999 не найдена");

        verify(articleRepository).findById(999L);
    }

    @Test
    @DisplayName("Создание статьи: сохранение сущности и возврат DTO")
    void createArticle_validDto_savesAndReturnsDto() {
        when(articleRepository.save(any(Article.class))).thenReturn(article);

        ArticleResponseDto result = articleService.createArticle(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("Тестовая статья");
        verify(articleRepository).save(any(Article.class));
    }

    @Test
    @DisplayName("PATCH статьи: успешное обновление существующей статьи")
    void updateArticle_whenFound_updatesAndReturnsDto() {
        ArticleUpdateRequestDto updateDto = ArticleUpdateRequestDto.builder()
                .title("Обновленный заголовок")
                .author("Новый автор")
                .build();

        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArticleResponseDto result = articleService.updateArticle(1L, updateDto);

        assertThat(result.getTitle()).isEqualTo("Обновленный заголовок");
        assertThat(result.getContent()).isEqualTo("Содержимое статьи"); // Не менялось
        assertThat(result.getAuthor()).isEqualTo("Новый автор");
        assertThat(result.getPublishedAt()).isEqualTo(article.getPublishedAt()); // Дата публикации не меняется при PATCH
        verify(articleRepository).save(article);
    }

    @Test
    @DisplayName("PATCH статьи: выброс 404 если статья не найдена")
    void updateArticle_whenNotFound_throwsException() {
        ArticleUpdateRequestDto updateDto = ArticleUpdateRequestDto.builder()
                .title("Заголовок")
                .build();

        when(articleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.updateArticle(999L, updateDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Статья с id 999 не найдена");

        verify(articleRepository, never()).save(any());
    }

    @Test
    @DisplayName("Удаление статьи: успешный вызов deleteById и удаление комментариев")
    void deleteArticle_whenFound_deletesSuccessfully() {
        when(articleRepository.existsById(1L)).thenReturn(true);

        articleService.deleteArticle(1L);

        verify(articleRepository).deleteById(1L);
        verify(commentRepository).deleteAllByContentId(1L);
    }

    @Test
    @DisplayName("Идемпотентное удаление статьи: не падает в ошибку, если ресурс не найден")
    void deleteArticle_whenNotFound_isIdempotent() {
        when(articleRepository.existsById(999L)).thenReturn(false);

        articleService.deleteArticle(999L);

        verify(articleRepository, never()).deleteById(anyLong());
    }
}
