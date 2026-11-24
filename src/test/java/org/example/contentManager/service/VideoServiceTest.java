package org.example.contentManager.service;

import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.dto.VideoResponseDto;
import org.example.contentManager.dto.VideoUpdateRequestDto;
import org.example.contentManager.entity.Video;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Модульные тесты VideoService")
class VideoServiceTest {

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ContentStatsService contentStatsService;

    @InjectMocks
    private VideoService videoService;

    private Video video;
    private VideoRequestDto requestDto;

    @BeforeEach
    void setUp() {
        video = Video.builder()
                .id(1L)
                .title("Архитектура ПО")
                .url("https://example.com/video.mp4")
                .durationSeconds(1800)
                .build();

        requestDto = VideoRequestDto.builder()
                .title("Архитектура ПО")
                .url("https://example.com/video.mp4")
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
    @DisplayName("Получение видео по ID: возврат DTO и учет просмотра")
    void getVideoById_whenFound_returnsDto() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));

        VideoResponseDto result = videoService.getVideoById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("Архитектура ПО");
        verify(videoRepository).findById(1L);
        verify(contentStatsService).recordView("VIDEO", 1L);
    }

    @Test
    @DisplayName("Получение видео по ID: исключение при отсутствии")
    void getVideoById_whenNotFound_throwsException() {
        when(videoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.getVideoById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Видео с id 999 не найдено");

        verify(videoRepository).findById(999L);
    }

    @Test
    @DisplayName("Создание видео: успешное сохранение и возврат DTO")
    void createVideo_validDto_savesAndReturnsDto() {
        when(videoRepository.save(any(Video.class))).thenReturn(video);

        VideoResponseDto result = videoService.createVideo(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Архитектура ПО");
        verify(videoRepository).save(any(Video.class));
    }

    @Test
    @DisplayName("PATCH видео: успешное обновление существующего видео")
    void updateVideo_whenFound_updates() {
        VideoUpdateRequestDto updateDto = VideoUpdateRequestDto.builder()
                .title("Новое видео")
                .durationSeconds(2400)
                .build();

        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VideoResponseDto result = videoService.updateVideo(1L, updateDto);

        assertThat(result.getTitle()).isEqualTo("Новое видео");
        assertThat(result.getUrl()).isEqualTo("https://example.com/video.mp4"); // Не менялся
        assertThat(result.getDurationSeconds()).isEqualTo(2400);
        verify(videoRepository).save(video);
    }

    @Test
    @DisplayName("PATCH видео: выброс 404 если видео не найдено")
    void updateVideo_whenNotFound_throwsException() {
        VideoUpdateRequestDto updateDto = VideoUpdateRequestDto.builder()
                .title("Видео")
                .build();

        when(videoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.updateVideo(999L, updateDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Видео с id 999 не найдено");

        verify(videoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Удаление видео: успешное удаление и очистка комментариев")
    void deleteVideo_whenFound_deletes() {
        when(videoRepository.existsById(1L)).thenReturn(true);

        videoService.deleteVideo(1L);

        verify(videoRepository).deleteById(1L);
        verify(commentRepository).deleteAllByContentId(1L);
    }

    @Test
    @DisplayName("Идемпотентное удаление видео: не падает, если объект отсутствует")
    void deleteVideo_whenNotFound_isIdempotent() {
        when(videoRepository.existsById(999L)).thenReturn(false);

        videoService.deleteVideo(999L);

        verify(videoRepository, never()).deleteById(anyLong());
    }
}
