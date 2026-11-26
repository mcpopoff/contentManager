package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.DataGeneratorSummaryDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.entity.Comment;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.entity.Video;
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
import java.util.List;
import java.util.Map;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataGeneratorService {

    private final ArticleRepository articleRepository;
    private final VideoRepository videoRepository;
    private final PodcastRepository podcastRepository;
    private final EpisodeRepository episodeRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;
    private final CacheManager cacheManager;

    private final Random random = new Random();

    private final static  int ENT_CNT = 10;
    private final static int EP_CNT = 5;

    /**
     * генерация статей
     */
    private List<Article> generateArticles(int count) {
        List<Article> articles = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            articles.add(Article.builder()
                    .title("статья #" + i)
                    .content("содержание #" + i)
                    .author("автор " + i)
                    .publishedAt(Instant.now().minus(i * 3L, ChronoUnit.DAYS))
                    .build());
        }
        return articleRepository.saveAll(articles);
    }

    /**
     * генерация видео
     */
    private List<Video> generateVideos(int count) {
        List<Video> videos = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            videos.add(Video.builder()
                    .title("видео #" + i)
                    .url("https://example.com/videos/v" + i + ".mp4")
                    .durationSeconds(600 + i * 180)
                    .build());
        }
        return videoRepository.saveAll(videos);
    }

    /**
     * генерация подкастов
     */
    private List<Podcast> generatePodcasts(int count) {
        List<Podcast> podcasts = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Podcast podcast = Podcast.builder()
                    .title("подкаст #" + i)
                    .build();

            for (int ep = 1; ep <= EP_CNT; ep++) {
                Episode episode = Episode.builder()
                        .podcast(podcast)
                        .episodeNumber(ep)
                        .title("эпизод " + ep + " подкаста #" + i + ": Тренды IT")
                        .audioUrl("https://example.com/podcasts/p" + i + "/ep" + ep + ".mp3")
                        .durationSeconds(1200 + ep * 150)
                        .build();
                podcast.addEpisode(episode);
            }
            podcasts.add(podcast);
        }
        return podcastRepository.saveAll(podcasts);
    }

    /**
     * генерация комментов
     */
    private void generateComments(List<Article> articles) {
        for (Article article : articles) {
            Comment rootComment = Comment.builder()
                    .contentId(article.getId())
                    .contentType("ARTICLE")
                    .author("комментатор_" + article.getId())
                    .text("текст комментария")
                    .createdAt(Instant.now().minus(2, ChronoUnit.HOURS))
                    .metadata(Map.of("rating", 5, "device", "web", "pinned", false))
                    .build();
            Comment savedRoot = commentRepository.save(rootComment);

            Comment reply = Comment.builder()
                    .contentId(article.getId())
                    .contentType("ARTICLE")
                    .author("комментатор_ответа")
                    .text("текст ответа")
                    .parentCommentId(savedRoot.getId())
                    .createdAt(Instant.now().minus(1, ChronoUnit.HOURS))
                    .metadata(Map.of("badge", "staff", "verified", true))
                    .build();
            commentRepository.save(reply);
        }
    }

    /**
     * кэширование просмотров
     */
    private void cacheStats(Article article) {
        int views = 10 + random.nextInt(90);
        for (int v = 0; v < views; v++) {
            contentStatsService.recordView("ARTICLE", article.getId());
        }
    }

    /**
     * кэширование просмотров
     */
    private void cacheStats(List<Article> articles) {
        articles.forEach(this::cacheStats);
    }

    /**
     * генератор данных
     */
    @Transactional
    public DataGeneratorSummaryDto seedData() {
        log.info("старт генерации тестовых данных...");
        List<Article> articles = generateArticles(ENT_CNT);
        List<Video> videos =  generateVideos(ENT_CNT);
        List<Podcast> podcasts = generatePodcasts(ENT_CNT);
        generateComments(articles);
        cacheStats(articles);


        log.info("генерация данных завершена: {} статей, {} видео, {} подкастов, {} эпизодов, {} комментариев",
                articles.size(), videos.size() ,podcasts.size(), podcasts.size() * EP_CNT, articles.size()*2);

        return DataGeneratorSummaryDto.builder()
                .message("тестовые данные успешно сгенерированы")
                .articlesCount(articles.size())
                .videosCount(videos.size())
                .podcastsCount(podcasts.size())
                .episodesCount(podcasts.size() * EP_CNT)
                .commentsCount(articles.size()*2)
                .build();
    }

    @Transactional
    public DataGeneratorSummaryDto clearData() {
        log.info("удаление данных");

        episodeRepository.deleteAll();
        podcastRepository.deleteAll();
        videoRepository.deleteAll();
        articleRepository.deleteAll();
        commentRepository.deleteAll();
        contentStatsService.clearAllStats();
        for (String cacheName : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }

        log.info("удаление данных ок");
        return DataGeneratorSummaryDto.builder()
                .message("ОК")
                .articlesCount(0)
                .videosCount(0)
                .podcastsCount(0)
                .episodesCount(0)
                .commentsCount(0)
                .build();
    }
}
