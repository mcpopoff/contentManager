package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.UpsertResult;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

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
        log.debug("Запрос всех эпизодов подкаста id={}", podcastId);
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
        log.debug("Запрос эпизода по id={}", episodeId);
        Episode episode = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Эпизод с id " + episodeId + " не найден"));

        try {
            contentStatsService.recordView("EPISODE", episodeId);
        } catch (Exception e) {
            log.warn("Не удалось записать просмотр в Redis для эпизода id={}: {}", episodeId, e.getMessage());
        }

        return mapToResponse(episode);
    }

    @Transactional
    @CacheEvict(value = "podcasts", allEntries = true)
    public EpisodeResponseDto createEpisode(Long podcastId, EpisodeRequestDto dto) {
        log.info("Создание эпизода для подкаста id={}: '{}'", podcastId, dto.getTitle());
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
    @CacheEvict(value = {"episodes", "podcasts"}, allEntries = true)
    public UpsertResult<EpisodeResponseDto> putEpisode(Long episodeId, EpisodeRequestDto dto) {
        log.info("Идемпотентное сохранение (PUT) эпизода с id={}", episodeId);
        Optional<Episode> existingOpt = episodeRepository.findById(episodeId);

        if (existingOpt.isPresent()) {
            Episode episode = existingOpt.get();
            episode.setEpisodeNumber(dto.getEpisodeNumber());
            episode.setTitle(dto.getTitle().trim());
            episode.setAudioUrl(dto.getAudioUrl().trim());
            episode.setDurationSeconds(dto.getDurationSeconds());

            if (dto.getPodcastId() != null && !dto.getPodcastId().equals(episode.getPodcast().getId())) {
                Podcast newPodcast = podcastRepository.findById(dto.getPodcastId())
                        .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + dto.getPodcastId() + " не найден"));
                episode.getPodcast().removeEpisode(episode);
                newPodcast.addEpisode(episode);
            }

            Episode updated = episodeRepository.save(episode);
            return new UpsertResult<>(mapToResponse(updated), false);
        } else {
            Long targetPodcastId = dto.getPodcastId();
            if (targetPodcastId == null) {
                // Если podcastId не указан, берем первый существующий подкаст или сообщаем об ошибке
                targetPodcastId = podcastRepository.findAll().stream()
                        .findFirst()
                        .map(Podcast::getId)
                        .orElseThrow(() -> new ResourceNotFoundException("Для создания эпизода необходим хотя бы один подкаст в БД"));
            } else if (!podcastRepository.existsById(targetPodcastId)) {
                throw new ResourceNotFoundException("Подкаст с id " + targetPodcastId + " не найден");
            }

            episodeRepository.upsertWithId(episodeId, targetPodcastId, dto.getEpisodeNumber(),
                    dto.getTitle().trim(), dto.getAudioUrl().trim(), dto.getDurationSeconds());
            Episode created = episodeRepository.findById(episodeId)
                    .orElseThrow(() -> new IllegalStateException("Не удалось получить созданный эпизод id=" + episodeId));
            return new UpsertResult<>(mapToResponse(created), true);
        }
    }

    @Transactional
    @CacheEvict(value = {"episodes", "podcasts"}, allEntries = true)
    public void deleteEpisode(Long episodeId) {
        log.info("Идемпотентное удаление эпизода id={}", episodeId);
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
