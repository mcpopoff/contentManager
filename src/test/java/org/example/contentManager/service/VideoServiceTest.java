package org.example.contentManager.service;

import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.dto.VideoResponseDto;
import org.example.contentManager.entity.Video;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoServiceTest {

    @Mock
    private VideoRepository videoRepository;

    @InjectMocks
    private VideoService videoService;

    private Video video;
    private VideoRequestDto requestDto;

    @BeforeEach
    void setUp() {
        video = Video.builder()
                .id(1L)
                .title("Архитектура ПО")
                .url("https://example.com/arch.mp4")
                .durationSeconds(1800)
                .build();

        requestDto = VideoRequestDto.builder()
                .title("Архитектура ПО")
                .url("https://example.com/arch.mp4")
                .durationSeconds(1800)
                .build();
    }

    @Test
    @DisplayName("Получение всех видео: возвращает список DTO")
    void getAllVideos_returnsList() {
        when(videoRepository.findAll()).thenReturn(List.of(video));

        List<VideoResponseDto> result = videoService.getAllVideos();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Архитектура ПО");
        verify(videoRepository).findAll();
    }

    @Test
    @DisplayName("Получение видео по ID: успешный возврат DTO")
    void getVideoById_whenFound_returnsDto() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));

        VideoResponseDto result = videoService.getVideoById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getDurationSeconds()).isEqualTo(1800);
        verify(videoRepository).findById(1L);
    }

    @Test
    @DisplayName("Получение видео по ID: выброс исключения, если видео не найдено")
    void getVideoById_whenNotFound_throwsException() {
        when(videoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.getVideoById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Видео с id 999 не найдено");

        verify(videoRepository).findById(999L);
    }

    @Test
    @DisplayName("Создание видео: успешное сохранение")
    void createVideo_savesAndReturnsDto() {
        when(videoRepository.save(any(Video.class))).thenReturn(video);

        VideoResponseDto result = videoService.createVideo(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Архитектура ПО");
        verify(videoRepository).save(any(Video.class));
    }

    @Test
    @DisplayName("Обновление видео: успешное обновление данных")
    void updateVideo_whenFound_updates() {
        VideoRequestDto updateDto = VideoRequestDto.builder()
                .title("Новое видео")
                .url("https://example.com/new.mp4")
                .durationSeconds(2400)
                .build();

        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VideoResponseDto result = videoService.updateVideo(1L, updateDto);

        assertThat(result.getTitle()).isEqualTo("Новое видео");
        assertThat(result.getDurationSeconds()).isEqualTo(2400);
        verify(videoRepository).save(video);
    }

    @Test
    @DisplayName("Удаление видео: успешное удаление")
    void deleteVideo_whenFound_deletes() {
        when(videoRepository.existsById(1L)).thenReturn(true);

        videoService.deleteVideo(1L);

        verify(videoRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Удаление видео: ошибка при отсутствии")
    void deleteVideo_whenNotFound_throwsException() {
        when(videoRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> videoService.deleteVideo(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Видео с id 999 не найдено");

        verify(videoRepository, never()).deleteById(any());
    }
}
