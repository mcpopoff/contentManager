package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.ContentStatsResponseDto;
import org.example.contentManager.dto.PopularContentDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.entity.Video;
import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.example.contentManager.repository.VideoRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContentStatsService {

    public static final String KEY_PREFIX_HOURLY = "content:views:hour:";
    public static final String KEY_TOTAL = "content:views:total";
    private static final DateTimeFormatter HOUR_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHH").withZone(ZoneOffset.UTC);

    private final StringRedisTemplate stringRedisTemplate;
    private final ArticleRepository articleRepository;
    private final VideoRepository videoRepository;
    private final PodcastRepository podcastRepository;
    private final EpisodeRepository episodeRepository;

    public void recordView(String contentType, Long contentId) {
        String normalizedType = normalizeContentType(contentType);
        String member = normalizedType + ":" + contentId;
        String currentHourKey = getCurrentHourKey();

        log.debug("Фиксация просмотра: member={}", member);
        stringRedisTemplate.opsForZSet().incrementScore(KEY_TOTAL, member, 1.0);
        stringRedisTemplate.opsForZSet().incrementScore(currentHourKey, member, 1.0);
        stringRedisTemplate.expire(currentHourKey, Duration.ofHours(48));
    }

    public List<PopularContentDto> getPopularContent(int limit, String window) {
        int boundedLimit = Math.max(1, Math.min(limit, 100));
        String key = "total".equalsIgnoreCase(window) ? KEY_TOTAL : getCurrentHourKey();
        log.info("Запрос популярного контента: key={} limit={}", key, boundedLimit);

        Set<ZSetOperations.TypedTuple<String>> tuples = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(key, 0, boundedLimit - 1);

        if (tuples == null || tuples.isEmpty()) {
            return Collections.emptyList();
        }

        List<PopularContentDto> result = new ArrayList<>();
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            String value = tuple.getValue();
            if (value == null || !value.contains(":")) {
                continue;
            }
            String[] parts = value.split(":", 2);
            String type = parts[0];
            Long id = Long.parseLong(parts[1]);
            Long views = tuple.getScore() != null ? tuple.getScore().longValue() : 0L;
            String title = resolveTitle(type, id);

            result.add(PopularContentDto.builder()
                    .contentType(type)
                    .contentId(id)
                    .title(title)
                    .views(views)
                    .build());
        }

        return result;
    }

    public ContentStatsResponseDto getViewStats(String contentType, Long contentId) {
        String normalizedType = normalizeContentType(contentType);
        String member = normalizedType + ":" + contentId;
        String currentHourKey = getCurrentHourKey();

        Double totalScore = stringRedisTemplate.opsForZSet().score(KEY_TOTAL, member);
        Double hourlyScore = stringRedisTemplate.opsForZSet().score(currentHourKey, member);

        return ContentStatsResponseDto.builder()
                .contentType(normalizedType)
                .contentId(contentId)
                .hourlyViews(hourlyScore != null ? hourlyScore.longValue() : 0L)
                .totalViews(totalScore != null ? totalScore.longValue() : 0L)
                .build();
    }

    public void clearAllStats() {
        log.info("Очистка всей статистики просмотров в Redis");
        Set<String> keys = stringRedisTemplate.keys("content:views:*");
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
    }

    private String getCurrentHourKey() {
        return KEY_PREFIX_HOURLY + HOUR_FORMATTER.format(Instant.now());
    }

    private String normalizeContentType(String type) {
        if (type == null || type.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Тип контента не может быть пустым");
        }
        String upper = type.trim().toUpperCase(Locale.ROOT);
        if (!upper.equals("ARTICLE") && !upper.equals("VIDEO") && !upper.equals("PODCAST") && !upper.equals("EPISODE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Недопустимый тип контента: " + type + ". Допустимые: ARTICLE, VIDEO, PODCAST, EPISODE");
        }
        return upper;
    }

    private String resolveTitle(String contentType, Long id) {
        try {
            return switch (contentType) {
                case "ARTICLE" -> articleRepository.findById(id).map(Article::getTitle).orElse("Статья #" + id);
                case "VIDEO" -> videoRepository.findById(id).map(Video::getTitle).orElse("Видео #" + id);
                case "PODCAST" -> podcastRepository.findById(id).map(Podcast::getTitle).orElse("Подкаст #" + id);
                case "EPISODE" -> episodeRepository.findById(id).map(Episode::getTitle).orElse("Эпизод #" + id);
                default -> "Материал #" + id;
            };
        } catch (Exception e) {
            log.warn("Не удалось разрешить заголовок для {}:{} - {}", contentType, id, e.getMessage());
            return contentType + " #" + id;
        }
    }
}
