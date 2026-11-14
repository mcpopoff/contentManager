package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.dto.PodcastResponseDto;
import org.example.contentManager.dto.UpsertResult;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PodcastService {

    private final PodcastRepository podcastRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;

    @Transactional(readOnly = true)
    public List<PodcastResponseDto> getAllPodcasts() {
        log.debug("Запрос списка всех подкастов");
        return podcastRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "podcasts", key = "#id")
    public PodcastResponseDto getPodcastById(Long id) {
        log.debug("Запрос подкаста по id={}", id);
        Podcast podcast = podcastRepository.findWithEpisodesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + id + " не найден"));

        try {
            contentStatsService.recordView("PODCAST", id);
        } catch (Exception e) {
            log.warn("Не удалось записать просмотр в Redis для подкаста id={}: {}", id, e.getMessage());
        }

        return mapToResponse(podcast);
    }

    @Transactional
    public PodcastResponseDto createPodcast(PodcastRequestDto dto) {
        log.info("Создание подкаста: заголовок='{}'", dto.getTitle());
        Podcast podcast = Podcast.builder()
                .title(dto.getTitle().trim())
                .build();
        return mapToResponse(podcastRepository.save(podcast));
    }

    @Transactional
    @CacheEvict(value = "podcasts", key = "#id")
    public UpsertResult<PodcastResponseDto> putPodcast(Long id, PodcastRequestDto dto) {
        log.info("Идемпотентное сохранение (PUT) подкаста с id={}", id);
        Optional<Podcast> existingOpt = podcastRepository.findById(id);

        if (existingOpt.isPresent()) {
            Podcast podcast = existingOpt.get();
            podcast.setTitle(dto.getTitle().trim());
            Podcast updated = podcastRepository.save(podcast);
            return new UpsertResult<>(mapToResponse(updated), false);
        } else {
            podcastRepository.upsertWithId(id, dto.getTitle().trim());
            Podcast created = podcastRepository.findById(id)
                    .orElseThrow(() -> new IllegalStateException("Не удалось получить созданный подкаст id=" + id));
            return new UpsertResult<>(mapToResponse(created), true);
        }
    }

    @Transactional
    @CacheEvict(value = "podcasts", key = "#id")
    public void deletePodcast(Long id) {
        log.info("Идемпотентное удаление подкаста id={}", id);
        if (podcastRepository.existsById(id)) {
            podcastRepository.deleteById(id);
            try {
                commentRepository.deleteAllByContentTypeAndContentId("PODCAST", id);
            } catch (Exception e) {
                log.warn("Не удалось очистить комментарии для подкаста id={}: {}", id, e.getMessage());
            }
        }
    }

    private PodcastResponseDto mapToResponse(Podcast podcast) {
        List<EpisodeResponseDto> episodeDtos = podcast.getEpisodes() == null ? Collections.emptyList() :
                podcast.getEpisodes().stream()
                        .sorted(Comparator.comparing(Episode::getEpisodeNumber, Comparator.nullsLast(Comparator.naturalOrder())))
                        .map(this::mapEpisodeToResponse)
                        .toList();

        return PodcastResponseDto.builder()
                .id(podcast.getId())
                .title(podcast.getTitle())
                .episodes(episodeDtos)
                .build();
    }

    private EpisodeResponseDto mapEpisodeToResponse(Episode episode) {
        return EpisodeResponseDto.builder()
                .id(episode.getId())
                .podcastId(episode.getPodcast() != null ? episode.getPodcast().getId() : null)
                .episodeNumber(episode.getEpisodeNumber())
                .title(episode.getTitle())
                .audioUrl(episode.getAudioUrl())
                .durationSeconds(episode.getDurationSeconds())
                .build();
    }
}
