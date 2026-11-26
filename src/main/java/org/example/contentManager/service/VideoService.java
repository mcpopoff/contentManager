package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.dto.VideoResponseDto;
import org.example.contentManager.dto.VideoUpdateRequestDto;
import org.example.contentManager.entity.Video;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.VideoRepository;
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
public class VideoService {

    private final VideoRepository videoRepository;
    private final CommentRepository commentRepository;
    private final ContentStatsService contentStatsService;

    @Transactional(readOnly = true)
    public List<VideoResponseDto> getAllVideos() {
        return videoRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "videos", key = "#id")
    public VideoResponseDto getVideoById(Long id) {
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Видео с id " + id + " не найдено"));

        try {
            contentStatsService.recordView("VIDEO", id);
        } catch (Exception e) {
            log.warn("Не удалось закэшировать просмотр видео id={}: {}", id, e.getMessage());
        }

        return mapToResponse(video);
    }

    @Transactional
    public VideoResponseDto createVideo(VideoRequestDto dto) {
        Video video = Video.builder()
                .title(dto.getTitle().trim())
                .url(dto.getUrl().trim())
                .durationSeconds(dto.getDurationSeconds())
                .build();
        return mapToResponse(videoRepository.save(video));
    }

    @Transactional
    public VideoResponseDto updateVideo(Long id, VideoUpdateRequestDto dto) {
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Видео с id " + id + " не найдено"));

        if (dto.getTitle() != null) {
            if (dto.getTitle().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Заголовок видео не должен быть пустым");
            }
            video.setTitle(dto.getTitle().trim());
        }
        if (dto.getUrl() != null) {
            if (dto.getUrl().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL видео не должен быть пустым");
            }
            video.setUrl(dto.getUrl().trim());
        }
        if (dto.getDurationSeconds() != null) {
            video.setDurationSeconds(dto.getDurationSeconds());
        }

        return mapToResponse(videoRepository.save(video));
    }

    @Transactional
    @CacheEvict(value = "videos", key = "#id")
    public void deleteVideo(Long id) {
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
