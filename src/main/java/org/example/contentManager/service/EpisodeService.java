package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EpisodeService {

    private final EpisodeRepository episodeRepository;
    private final PodcastRepository podcastRepository;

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
    public EpisodeResponseDto getEpisodeById(Long episodeId) {
        return episodeRepository.findById(episodeId)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Эпизод с id " + episodeId + " не найден"));
    }

    @Transactional
    public EpisodeResponseDto createEpisode(Long podcastId, EpisodeRequestDto dto) {
        Podcast podcast = podcastRepository.findById(podcastId)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + podcastId + " не найден"));

        Episode episode = Episode.builder()
                .podcast(podcast)
                .episodeNumber(dto.getEpisodeNumber())
                .title(dto.getTitle())
                .audioUrl(dto.getAudioUrl())
                .durationSeconds(dto.getDurationSeconds())
                .build();

        podcast.addEpisode(episode);
        return mapToResponse(episodeRepository.save(episode));
    }

    @Transactional
    public EpisodeResponseDto updateEpisode(Long episodeId, EpisodeRequestDto dto) {
        Episode episode = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Эпизод с id " + episodeId + " не найден"));

        episode.setEpisodeNumber(dto.getEpisodeNumber());
        episode.setTitle(dto.getTitle());
        episode.setAudioUrl(dto.getAudioUrl());
        episode.setDurationSeconds(dto.getDurationSeconds());

        return mapToResponse(episodeRepository.save(episode));
    }

    @Transactional
    public void deleteEpisode(Long episodeId) {
        Episode episode = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new ResourceNotFoundException("Эпизод с id " + episodeId + " не найден"));

        if (episode.getPodcast() != null) {
            episode.getPodcast().removeEpisode(episode);
        }
        episodeRepository.delete(episode);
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
