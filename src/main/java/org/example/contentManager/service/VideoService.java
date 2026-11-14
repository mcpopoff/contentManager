package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.UpsertResult;
import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.dto.VideoResponseDto;
import org.example.contentManager.entity.Video;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.VideoRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoService {

    private final VideoRepository videoRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;

    @Transactional(readOnly = true)
    public List<VideoResponseDto> getAllVideos() {
        log.debug("Запрос списка всех видео");
        return videoRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "videos", key = "#id")
    public VideoResponseDto getVideoById(Long id) {
        log.debug("Запрос видео по id={}", id);
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Видео с id " + id + " не найдено"));

        try {
            contentStatsService.recordView("VIDEO", id);
        } catch (Exception e) {
            log.warn("Не удалось записать просмотр в Redis для видео id={}: {}", id, e.getMessage());
        }

        return mapToResponse(video);
    }

    @Transactional
    public VideoResponseDto createVideo(VideoRequestDto dto) {
        log.info("Создание видео: заголовок='{}', url='{}'", dto.getTitle(), dto.getUrl());
        Video video = Video.builder()
                .title(dto.getTitle().trim())
                .url(dto.getUrl().trim())
                .durationSeconds(dto.getDurationSeconds())
                .build();
        return mapToResponse(videoRepository.save(video));
    }

    @Transactional
    @CacheEvict(value = "videos", key = "#id")
    public UpsertResult<VideoResponseDto> putVideo(Long id, VideoRequestDto dto) {
        log.info("Идемпотентное сохранение (PUT) видео с id={}", id);
        Optional<Video> existingOpt = videoRepository.findById(id);

        if (existingOpt.isPresent()) {
            Video video = existingOpt.get();
            video.setTitle(dto.getTitle().trim());
            video.setUrl(dto.getUrl().trim());
            video.setDurationSeconds(dto.getDurationSeconds());
            Video updated = videoRepository.save(video);
            return new UpsertResult<>(mapToResponse(updated), false);
        } else {
            videoRepository.upsertWithId(id, dto.getTitle().trim(), dto.getUrl().trim(), dto.getDurationSeconds());
            Video created = videoRepository.findById(id)
                    .orElseThrow(() -> new IllegalStateException("Не удалось получить созданное видео id=" + id));
            return new UpsertResult<>(mapToResponse(created), true);
        }
    }

    @Transactional
    @CacheEvict(value = "videos", key = "#id")
    public void deleteVideo(Long id) {
        log.info("Идемпотентное удаление видео id={}", id);
        if (videoRepository.existsById(id)) {
            videoRepository.deleteById(id);
            try {
                commentRepository.deleteAllByContentTypeAndContentId("VIDEO", id);
            } catch (Exception e) {
                log.warn("Не удалось очистить комментарии для видео id={}: {}", id, e.getMessage());
            }
        }
    }

    private VideoResponseDto mapToResponse(Video video) {
        return VideoResponseDto.builder()
                .id(video.getId())
                .title(video.getTitle())
                .url(video.getUrl())
                .durationSeconds(video.getDurationSeconds())
                .build();
    }
}
