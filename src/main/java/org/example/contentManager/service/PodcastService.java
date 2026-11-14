package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.dto.PodcastResponseDto;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.PodcastRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PodcastService {

    private final PodcastRepository podcastRepository;

    @Transactional(readOnly = true)
    public List<PodcastResponseDto> getAllPodcasts() {
        return podcastRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PodcastResponseDto getPodcastById(Long id) {
        return podcastRepository.findWithEpisodesById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + id + " не найден"));
    }

    @Transactional
    public PodcastResponseDto createPodcast(PodcastRequestDto dto) {
        Podcast podcast = Podcast.builder()
                .title(dto.getTitle())
                .build();
        return mapToResponse(podcastRepository.save(podcast));
    }

    @Transactional
    public PodcastResponseDto updatePodcast(Long id, PodcastRequestDto dto) {
        Podcast podcast = podcastRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Подкаст с id " + id + " не найден"));

        podcast.setTitle(dto.getTitle());
        return mapToResponse(podcastRepository.save(podcast));
    }

    @Transactional
    public void deletePodcast(Long id) {
        if (!podcastRepository.existsById(id)) {
            throw new ResourceNotFoundException("Подкаст с id " + id + " не найден");
        }
        podcastRepository.deleteById(id);
    }

    public PodcastResponseDto mapToResponse(Podcast podcast) {
        List<EpisodeResponseDto> episodeDtos = podcast.getEpisodes() != null
                ? podcast.getEpisodes().stream().map(this::mapEpisodeToResponse).toList()
                : Collections.emptyList();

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
