package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.dto.PodcastResponseDto;
import org.example.contentManager.dto.PodcastShortResponseDto;
import org.example.contentManager.dto.PodcastUpdateRequestDto;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PodcastService {

    private final PodcastRepository podcastRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;

    @Transactional(readOnly = true)
    public List<PodcastResponseDto> getAllPodcasts() {
        return podcastRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PodcastShortResponseDto> getAllPodcastsWithoutEpisodes() {
        return podcastRepository.findAll().stream()
                .map(this::mapToShortResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "podcasts", key = "#id")
    public PodcastResponseDto getPodcastById(Long id) {
        Podcast podcast = podcastRepository.findWithEpisodesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + id + " не найден"));

        try {
            contentStatsService.recordView("PODCAST", id);
        } catch (Exception e) {
            log.warn("Не удалось закэшировать просмотр подкаста id={}: {}", id, e.getMessage());
        }

        return mapToResponse(podcast);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "podcasts_short", key = "#id")
    public PodcastShortResponseDto getPodcastWithoutEpisodesById(Long id) {
        Podcast podcast = podcastRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + id + " не найден"));

        try {
            contentStatsService.recordView("PODCAST", id);
        } catch (Exception e) {
            log.warn("Не удалось закэшировать просмотр подкаста id={}: {}", id, e.getMessage());
        }

        return mapToShortResponse(podcast);
    }

    @Transactional
    public PodcastResponseDto createPodcast(PodcastRequestDto dto) {
        Podcast podcast = Podcast.builder()
                .title(dto.getTitle().trim())
                .build();
        return mapToResponse(podcastRepository.save(podcast));
    }

    @Transactional
    public PodcastResponseDto updatePodcast(Long id, PodcastUpdateRequestDto dto) {
        Podcast podcast = podcastRepository.findWithEpisodesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + id + " не найден"));

        if (dto.getTitle() != null) {
            if (dto.getTitle().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Название подкаста не должно быть пустым");
            }
            podcast.setTitle(dto.getTitle().trim());
        }

        return mapToResponse(podcastRepository.save(podcast));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "podcasts", key = "#id"),
            @CacheEvict(value = "podcasts_short", key = "#id")
    })
    public void deletePodcast(Long id) {
        if (podcastRepository.existsById(id)) {
            podcastRepository.deleteById(id);
            try {
                commentRepository.deleteAllByContentTypeAndContentId("PODCAST", id);
            } catch (Exception e) {
                log.warn("Не удалось очистить комментарии для подкаста id={}: {}", id, e.getMessage());
            }
        }
    }

    private PodcastShortResponseDto mapToShortResponse(Podcast podcast) {
        return PodcastShortResponseDto.builder()
                .id(podcast.getId())
                .title(podcast.getTitle())
                .build();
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
