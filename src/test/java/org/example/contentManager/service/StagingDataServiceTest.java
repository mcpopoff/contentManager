package org.example.contentManager.service;

import org.example.contentManager.dto.StagingDataSummaryDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.entity.Video;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.example.contentManager.repository.VideoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StagingDataServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private EpisodeRepository episodeRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ContentStatsService contentStatsService;

    @Mock
    private CacheManager cacheManager;

    @InjectMocks
    private StagingDataService stagingDataService;

    @Test
    @DisplayName("Генерация данных для staging: создает по 10 статей, видео, подкастов")
    void seedData_createsRequiredCounts() {
        List<Article> articles = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            articles.add(Article.builder().id(i).title("Статья " + i).build());
        }
        List<Video> videos = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            videos.add(Video.builder().id(i).title("Видео " + i).build());
        }

        when(articleRepository.saveAll(anyList())).thenReturn(articles);
        when(videoRepository.saveAll(anyList())).thenReturn(videos);
        when(podcastRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(commentRepository.save(any(org.example.contentManager.mongo.CommentDocument.class)))
                .thenAnswer(inv -> {
                    org.example.contentManager.mongo.CommentDocument doc = inv.getArgument(0);
                    if (doc.getId() == null) doc.setId("c_mock");
                    return doc;
                });

        StagingDataSummaryDto summary = stagingDataService.seedData();

        assertThat(summary.getArticlesCount()).isEqualTo(10);
        assertThat(summary.getVideosCount()).isEqualTo(10);
        assertThat(summary.getPodcastsCount()).isEqualTo(10);
        assertThat(summary.getEpisodesCount()).isBetween(20, 70); // 10 подкастов по 2-7 эпизодов
        verify(articleRepository).saveAll(anyList());
        verify(videoRepository).saveAll(anyList());
        verify(podcastRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("Полная очистка данных: вызывает удаление во всех хранилищах")
    void clearData_callsDeleteAllOnRepositories() {
        when(cacheManager.getCacheNames()).thenReturn(Collections.emptyList());

        StagingDataSummaryDto summary = stagingDataService.clearData();

        assertThat(summary.getMessage()).contains("успешно очищены");
        verify(episodeRepository).deleteAll();
        verify(podcastRepository).deleteAll();
        verify(videoRepository).deleteAll();
        verify(articleRepository).deleteAll();
        verify(commentRepository).deleteAll();
        verify(contentStatsService).clearAllStats();
    }
}
