package org.example.contentManager.service;

import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.EpisodeUpdateRequestDto;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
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
@DisplayName("Модульные тесты EpisodeService")
class EpisodeServiceTest {

    @Mock
    private EpisodeRepository episodeRepository;

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ContentStatsService contentStatsService;

    @InjectMocks
    private EpisodeService episodeService;

    private Podcast podcast;
    private Episode episode;
    private EpisodeRequestDto requestDto;

    @BeforeEach
    void setUp() {
        podcast = Podcast.builder()
                .id(1L)
                .title("Подкаст про архитектуру")
                .episodes(new ArrayList<>())
                .build();

        episode = Episode.builder()
                .id(10L)
                .podcast(podcast)
                .episodeNumber(1)
                .title("Пилотный выпуск")
                .audioUrl("https://example.com/audio.mp3")
                .durationSeconds(1800)
                .build();

        podcast.getEpisodes().add(episode);

        requestDto = EpisodeRequestDto.builder()
                .podcastId(1L)
                .episodeNumber(1)
                .title("Пилотный выпуск")
                .audioUrl("https://example.com/audio.mp3")
                .durationSeconds(1800)
                .build();
    }

    @Test
    @DisplayName("Получение списка эпизодов подкаста: успешный возврат")
    void getEpisodesByPodcastId_whenPodcastExists_returnsList() {
        when(podcastRepository.existsById(1L)).thenReturn(true);
        when(episodeRepository.findAllByPodcastIdOrderByEpisodeNumberAsc(1L)).thenReturn(List.of(episode));

        List<EpisodeResponseDto> result = episodeService.getEpisodesByPodcastId(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Пилотный выпуск");
        verify(episodeRepository).findAllByPodcastIdOrderByEpisodeNumberAsc(1L);
    }

    @Test
    @DisplayName("Получение списка эпизодов: ошибка если подкаст не найден")
    void getEpisodesByPodcastId_whenPodcastNotFound_throwsException() {
        when(podcastRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> episodeService.getEpisodesByPodcastId(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(episodeRepository, never()).findAllByPodcastIdOrderByEpisodeNumberAsc(anyLong());
    }

    @Test
    @DisplayName("Получение эпизода по ID: успешный возврат и учет просмотра")
    void getEpisodeById_whenFound_returnsDto() {
        when(episodeRepository.findById(10L)).thenReturn(Optional.of(episode));

        EpisodeResponseDto result = episodeService.getEpisodeById(10L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getTitle()).isEqualTo("Пилотный выпуск");
        verify(episodeRepository).findById(10L);
        verify(contentStatsService).recordView("EPISODE", 10L);
    }

    @Test
    @DisplayName("Получение эпизода по ID: выброс исключения при отсутствии")
    void getEpisodeById_whenNotFound_throwsException() {
        when(episodeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> episodeService.getEpisodeById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Эпизод с id 999 не найден");

        verify(episodeRepository).findById(999L);
    }

    @Test
    @DisplayName("Создание эпизода: успешное сохранение в подкаст")
    void createEpisode_whenPodcastExists_savesEpisode() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));
        when(episodeRepository.save(any(Episode.class))).thenReturn(episode);

        EpisodeResponseDto result = episodeService.createEpisode(1L, requestDto);

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Пилотный выпуск");
        verify(episodeRepository).save(any(Episode.class));
    }

    @Test
    @DisplayName("Создание эпизода: ошибка если подкаст не найден")
    void createEpisode_whenPodcastNotFound_throwsException() {
        when(podcastRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> episodeService.createEpisode(999L, requestDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(episodeRepository, never()).save(any());
    }

    @Test
    @DisplayName("PATCH эпизода: успешное обновление существующего")
    void updateEpisode_whenFound_updates() {
        EpisodeUpdateRequestDto updateDto = EpisodeUpdateRequestDto.builder()
                .episodeNumber(2)
                .title("Обновленный выпуск")
                .durationSeconds(2000)
                .build();

        when(episodeRepository.findById(10L)).thenReturn(Optional.of(episode));
        when(episodeRepository.save(any(Episode.class))).thenAnswer(inv -> inv.getArgument(0));

        EpisodeResponseDto result = episodeService.updateEpisode(10L, updateDto);

        assertThat(result.getEpisodeNumber()).isEqualTo(2);
        assertThat(result.getTitle()).isEqualTo("Обновленный выпуск");
        assertThat(result.getAudioUrl()).isEqualTo("https://example.com/audio.mp3"); // Не менялся
        assertThat(result.getDurationSeconds()).isEqualTo(2000);
        verify(episodeRepository).save(episode);
    }

    @Test
    @DisplayName("PATCH эпизода: выброс 404 если эпизод не найден")
    void updateEpisode_whenNotFound_throwsException() {
        EpisodeUpdateRequestDto updateDto = EpisodeUpdateRequestDto.builder()
                .title("Новый эпизод")
                .build();

        when(episodeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> episodeService.updateEpisode(999L, updateDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Эпизод с id 999 не найден");

        verify(episodeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Удаление эпизода: успешное удаление и очистка комментариев")
    void deleteEpisode_whenFound_deletes() {
        when(episodeRepository.findById(10L)).thenReturn(Optional.of(episode));

        episodeService.deleteEpisode(10L);

        verify(episodeRepository).delete(episode);
        verify(commentRepository).deleteAllByContentId(10L);
    }

    @Test
    @DisplayName("Идемпотентное удаление эпизода: не падает, если объект отсутствует")
    void deleteEpisode_whenNotFound_isIdempotent() {
        when(episodeRepository.findById(999L)).thenReturn(Optional.empty());

        episodeService.deleteEpisode(999L);

        verify(episodeRepository, never()).delete(any());
    }
}
