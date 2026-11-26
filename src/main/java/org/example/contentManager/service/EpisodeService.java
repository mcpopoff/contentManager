package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.EpisodeUpdateRequestDto;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EpisodeService {

    private final EpisodeRepository episodeRepository;
    private final PodcastRepository podcastRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;

    @Transactional(readOnly = true)
    public List<EpisodeResponseDto> getEpisodesByPodcastId(Long podcastId) {
        if (!podcastRepository.existsById(podcastId)) {
            throw new ResourceNotFoundException("Подкаст с id " + podcastId + " не найден");
        }
        return episodeRepository.findAllByPodcastIdOrderByEpisodeNumberAsc(podcastId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "episodes", key = "#episodeId")
    public EpisodeResponseDto getEpisodeById(Long episodeId) {
        Episode episode = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Эпизод с id " + episodeId + " не найден"));

        try {
            contentStatsService.recordView("EPISODE", episodeId);
        } catch (Exception e) {
            log.warn("Не удалось закэшировать просмотр эпизода id={}: {}", episodeId, e.getMessage());
        }

        return mapToResponse(episode);
    }

    @Transactional
    @CacheEvict(value = "podcasts", allEntries = true)
    public EpisodeResponseDto createEpisode(Long podcastId, EpisodeRequestDto dto) {
        Podcast podcast = podcastRepository.findById(podcastId)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + podcastId + " не найден"));

        Episode episode = Episode.builder()
                .podcast(podcast)
                .episodeNumber(dto.getEpisodeNumber())
                .title(dto.getTitle().trim())
                .audioUrl(dto.getAudioUrl().trim())
                .durationSeconds(dto.getDurationSeconds())
                .build();

        podcast.addEpisode(episode);
        return mapToResponse(episodeRepository.save(episode));
    }

    @Transactional
    public EpisodeResponseDto updateEpisode(Long episodeId, EpisodeUpdateRequestDto dto) {
        Episode episode = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Эпизод с id " + episodeId + " не найден"));

        if (dto.getEpisodeNumber() != null) {
            episode.setEpisodeNumber(dto.getEpisodeNumber());
        }
        if (dto.getTitle() != null) {
            if (dto.getTitle().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Заголовок эпизода не должен быть пустым");
            }
            episode.setTitle(dto.getTitle().trim());
        }
        if (dto.getAudioUrl() != null) {
            if (dto.getAudioUrl().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL аудиофайла не должен быть пустым");
            }
            episode.setAudioUrl(dto.getAudioUrl().trim());
        }
        if (dto.getDurationSeconds() != null) {
            episode.setDurationSeconds(dto.getDurationSeconds());
        }

        if (dto.getPodcastId() != null && (episode.getPodcast() == null || !dto.getPodcastId().equals(episode.getPodcast().getId()))) {
            Podcast newPodcast = podcastRepository.findById(dto.getPodcastId())
                    .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + dto.getPodcastId() + " не найден"));
            if (episode.getPodcast() != null) {
                episode.getPodcast().removeEpisode(episode);
            }
            newPodcast.addEpisode(episode);
        }

        return mapToResponse(episodeRepository.save(episode));
    }

    @Transactional
    @CacheEvict(value = {"episodes", "podcasts"}, allEntries = true)
    public void deleteEpisode(Long episodeId) {
        episodeRepository.findById(episodeId).ifPresent(episode -> {
            if (episode.getPodcast() != null) {
                episode.getPodcast().removeEpisode(episode);
            }
            episodeRepository.delete(episode);
            try {
                commentRepository.deleteAllByContentTypeAndContentId("EPISODE", episodeId);
            } catch (Exception e) {
                log.warn("Не удалось очистить комментарии для эпизода id={}: {}", episodeId, e.getMessage());
            }
        });
    }

    private EpisodeResponseDto mapToResponse(Episode episode) {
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
