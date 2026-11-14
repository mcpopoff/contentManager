package org.example.contentManager.service;

import lombok.RequiredArgsConstructor;
import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.dto.VideoResponseDto;
import org.example.contentManager.entity.Video;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.VideoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VideoService {

    private final VideoRepository videoRepository;

    @Transactional(readOnly = true)
    public List<VideoResponseDto> getAllVideos() {
        return videoRepository.findAll().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VideoResponseDto getVideoById(Long id) {
        return videoRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Видео с id " + id + " не найдено"));
    }

    @Transactional
    public VideoResponseDto createVideo(VideoRequestDto dto) {
        Video video = Video.builder()
                .title(dto.getTitle())
                .url(dto.getUrl())
                .durationSeconds(dto.getDurationSeconds())
                .build();
        return mapToResponse(videoRepository.save(video));
    }

    @Transactional
    public VideoResponseDto updateVideo(Long id, VideoRequestDto dto) {
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Видео с id " + id + " не найдено"));

        video.setTitle(dto.getTitle());
        video.setUrl(dto.getUrl());
        video.setDurationSeconds(dto.getDurationSeconds());

        return mapToResponse(videoRepository.save(video));
    }

    @Transactional
    public void deleteVideo(Long id) {
        if (!videoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Видео с id " + id + " не найдено");
        }
        videoRepository.deleteById(id);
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
