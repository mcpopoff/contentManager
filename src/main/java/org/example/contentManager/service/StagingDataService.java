package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.StagingDataSummaryDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.entity.Video;
import org.example.contentManager.mongo.CommentDocument;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.example.contentManager.repository.VideoRepository;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class StagingDataService {

    private final ArticleRepository articleRepository;
    private final VideoRepository videoRepository;
    private final PodcastRepository podcastRepository;
    private final EpisodeRepository episodeRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;
    private final CacheManager cacheManager;

    private final Random random = new Random();

    @Transactional
    public StagingDataSummaryDto seedData() {
        log.info("Начало генерации тестовых данных для профиля staging...");

        // 1. Генерация 10 статей
        List<Article> articles = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            articles.add(Article.builder()
                    .title("Статья #" + i + ": Современная разработка на Spring Boot")
                    .content("Подробный материал выпуска #" + i + " о микросервисах, базах данных и контейнеризации.")
                    .author("Автор " + (char) ('А' + (i % 5)))
                    .publishedAt(Instant.now().minus(i * 3L, ChronoUnit.DAYS))
                    .build());
        }
        List<Article> savedArticles = articleRepository.saveAll(articles);

        // 2. Генерация 10 видео
        List<Video> videos = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            videos.add(Video.builder()
                    .title("Видео #" + i + ": Обзор архитектурных паттернов")
                    .url("https://media.portal.example.com/videos/v" + i + ".mp4")
                    .durationSeconds(600 + i * 180)
                    .build());
        }
        List<Video> savedVideos = videoRepository.saveAll(videos);

        // 3. Генерация 10 подкастов и для каждого от 2 до 7 эпизодов
        List<Podcast> podcasts = new ArrayList<>();
        int totalEpisodes = 0;
        for (int i = 1; i <= 10; i++) {
            Podcast podcast = Podcast.builder()
                    .title("Подкаст #" + i + ": Инженерные истории")
                    .build();

            int episodesCount = 2 + random.nextInt(6); // Рандомно от 2 до 7 эпизодов включительно
            for (int ep = 1; ep <= episodesCount; ep++) {
                Episode episode = Episode.builder()
                        .podcast(podcast)
                        .episodeNumber(ep)
                        .title("Выпуск " + ep + " подкаста #" + i + ": Тренды IT")
                        .audioUrl("https://media.portal.example.com/podcasts/p" + i + "/ep" + ep + ".mp3")
                        .durationSeconds(1200 + ep * 150)
                        .build();
                podcast.addEpisode(episode);
                totalEpisodes++;
            }
            podcasts.add(podcast);
        }
        podcastRepository.saveAll(podcasts);

        // 4. Генерация комментариев в MongoDB с гибкими метаданными и вложенными ответами
        int totalComments = 0;
        for (Article article : savedArticles) {
            CommentDocument rootComment = CommentDocument.builder()
                    .contentType("ARTICLE")
                    .contentId(article.getId())
                    .author("Читатель_" + article.getId())
                    .text("Очень полезная статья, спасибо автору!")
                    .createdAt(Instant.now().minus(2, ChronoUnit.HOURS))
                    .updatedAt(Instant.now().minus(2, ChronoUnit.HOURS))
                    .metadata(Map.of("rating", 5, "device", "web", "pinned", false))
                    .build();
            CommentDocument savedRoot = commentRepository.save(rootComment);
            totalComments++;

            CommentDocument reply = CommentDocument.builder()
                    .contentType("ARTICLE")
                    .contentId(article.getId())
                    .author("Модератор")
                    .text("Спасибо за отзыв! Рады стараться.")
                    .parentCommentId(savedRoot.getId())
                    .createdAt(Instant.now().minus(1, ChronoUnit.HOURS))
                    .updatedAt(Instant.now().minus(1, ChronoUnit.HOURS))
                    .metadata(Map.of("badge", "staff", "verified", true))
                    .build();
            commentRepository.save(reply);
            totalComments++;

            // 5. Инициализация просмотров в Redis
            int views = 10 + random.nextInt(90);
            for (int v = 0; v < views; v++) {
                contentStatsService.recordView("ARTICLE", article.getId());
            }
        }

        log.info("Генерация данных завершена: 10 статей, 10 видео, 10 подкастов (всего {} эпизодов), {} комментариев",
                totalEpisodes, totalComments);

        return StagingDataSummaryDto.builder()
                .message("Тестовые данные успешно сгенерированы")
                .articlesCount(savedArticles.size())
                .videosCount(savedVideos.size())
                .podcastsCount(podcasts.size())
                .episodesCount(totalEpisodes)
                .commentsCount(totalComments)
                .build();
    }

    @Transactional
    public StagingDataSummaryDto clearData() {
        log.info("Начало полной очистки тестовых данных...");

        // 1. Очистка реляционных данных в PostgreSQL (с учетом связей)
        episodeRepository.deleteAll();
        podcastRepository.deleteAll();
        videoRepository.deleteAll();
        articleRepository.deleteAll();

        // 2. Очистка комментариев в MongoDB
        try {
            commentRepository.deleteAll();
        } catch (Exception e) {
            log.warn("Ошибка при очистке MongoDB: {}", e.getMessage());
        }

        // 3. Очистка статистики в Redis
        try {
            contentStatsService.clearAllStats();
        } catch (Exception e) {
            log.warn("Ошибка при очистке Redis статистики: {}", e.getMessage());
        }

        // 4. Очистка кэшей
        try {
            for (String cacheName : cacheManager.getCacheNames()) {
                Cache cache = cacheManager.getCache(cacheName);
                if (cache != null) {
                    cache.clear();
                }
            }
        } catch (Exception e) {
            log.warn("Ошибка при очистке кэша: {}", e.getMessage());
        }

        log.info("Полная очистка тестовых данных успешно завершена.");
        return StagingDataSummaryDto.builder()
                .message("База данных, MongoDB и кэши успешно очищены")
                .articlesCount(0)
                .videosCount(0)
                .podcastsCount(0)
                .episodesCount(0)
                .commentsCount(0)
                .build();
    }
}
