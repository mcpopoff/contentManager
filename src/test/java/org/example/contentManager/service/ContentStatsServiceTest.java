package org.example.contentManager.service;

import org.example.contentManager.dto.ContentStatsResponseDto;
import org.example.contentManager.dto.PopularContentDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.example.contentManager.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.DefaultTypedTuple;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentStatsServiceTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private EpisodeRepository episodeRepository;

    @InjectMocks
    private ContentStatsService contentStatsService;

    @BeforeEach
    void setUp() {
        when(stringRedisTemplate.opsForZSet()).thenReturn(zSetOperations);
    }

    @Test
    @DisplayName("Фиксация просмотра: увеличивает счетчик в total и почасовом Sorted Set")
    void recordView_incrementsScoreInBothSets() {
        contentStatsService.recordView("ARTICLE", 1L);

        verify(zSetOperations).incrementScore("content:views:total", "ARTICLE:1", 1.0);
        verify(zSetOperations).incrementScore(startsWith("content:views:hour:"), eq("ARTICLE:1"), eq(1.0));
        verify(stringRedisTemplate).expire(startsWith("content:views:hour:"), any(java.time.Duration.class));
    }

    @Test
    @DisplayName("Получение рейтинга популярного: возвращает список с именами из репозитория")
    void getPopularContent_returnsRankedList() {
        Set<ZSetOperations.TypedTuple<String>> tuples = new LinkedHashSet<>();
        tuples.add(new DefaultTypedTuple<>("ARTICLE:1", 45.0));

        when(zSetOperations.reverseRangeWithScores(anyString(), eq(0L), eq(9L))).thenReturn(tuples);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(Article.builder().id(1L).title("Тестовая статья").build()));

        List<PopularContentDto> popular = contentStatsService.getPopularContent(10, "hour");

        assertThat(popular).hasSize(1);
        assertThat(popular.get(0).getContentType()).isEqualTo("ARTICLE");
        assertThat(popular.get(0).getContentId()).isEqualTo(1L);
        assertThat(popular.get(0).getTitle()).isEqualTo("Тестовая статья");
        assertThat(popular.get(0).getViews()).isEqualTo(45L);
    }

    @Test
    @DisplayName("Получение статистики просмотров конкретного материала")
    void getViewStats_returnsCorrectCounts() {
        when(zSetOperations.score(eq("content:views:total"), eq("ARTICLE:1"))).thenReturn(100.0);
        when(zSetOperations.score(startsWith("content:views:hour:"), eq("ARTICLE:1"))).thenReturn(15.0);

        ContentStatsResponseDto stats = contentStatsService.getViewStats("ARTICLE", 1L);

        assertThat(stats.getContentType()).isEqualTo("ARTICLE");
        assertThat(stats.getContentId()).isEqualTo(1L);
        assertThat(stats.getTotalViews()).isEqualTo(100L);
        assertThat(stats.getHourlyViews()).isEqualTo(15L);
    }
}
