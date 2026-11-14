package org.example.contentManager.service;

import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.EpisodeResponseDto;
import org.example.contentManager.dto.UpsertResult;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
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
                .title("Tech Talk")
                .episodes(new ArrayList<>())
                .build();

        episode = Episode.builder()
                .id(10L)
                .podcast(podcast)
                .episodeNumber(1)
                .title("Первый выпуск")
                .audioUrl("https://example.com/audio1.mp3")
                .durationSeconds(1500)
                .build();

        requestDto = EpisodeRequestDto.builder()
                .podcastId(1L)
                .episodeNumber(1)
                .title("Первый выпуск")
                .audioUrl("https://example.com/audio1.mp3")
                .durationSeconds(1500)
                .build();
    }

    @Test
    @DisplayName("Получение эпизодов подкаста: возвращает список")
    void getEpisodesByPodcastId_whenPodcastExists_returnsList() {
        when(podcastRepository.existsById(1L)).thenReturn(true);
        when(episodeRepository.findAllByPodcastIdOrderByEpisodeNumberAsc(1L)).thenReturn(List.of(episode));

        List<EpisodeResponseDto> result = episodeService.getEpisodesByPodcastId(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Первый выпуск");
        assertThat(result.get(0).getPodcastId()).isEqualTo(1L);
        verify(episodeRepository).findAllByPodcastIdOrderByEpisodeNumberAsc(1L);
    }

    @Test
    @DisplayName("Получение эпизодов подкаста: исключение если подкаст не существует")
    void getEpisodesByPodcastId_whenPodcastNotFound_throwsException() {
        when(podcastRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> episodeService.getEpisodesByPodcastId(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(episodeRepository, never()).findAllByPodcastIdOrderByEpisodeNumberAsc(any());
    }

    @Test
    @DisplayName("Получение эпизода по ID: успешный возврат DTO и учет в Redis")
    void getEpisodeById_whenFound_returnsDto() {
        when(episodeRepository.findById(10L)).thenReturn(Optional.of(episode));

        EpisodeResponseDto result = episodeService.getEpisodeById(10L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getEpisodeNumber()).isEqualTo(1);
        verify(episodeRepository).findById(10L);
        verify(contentStatsService).recordView("EPISODE", 10L);
    }

    @Test
    @DisplayName("Получение эпизода по ID: ошибка если не найден")
    void getEpisodeById_whenNotFound_throwsException() {
        when(episodeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> episodeService.getEpisodeById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Эпизод с id 999 не найден");

        verify(episodeRepository).findById(999L);
    }

    @Test
    @DisplayName("Создание эпизода: привязка к подкасту и сохранение")
    void createEpisode_whenPodcastExists_savesEpisode() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));
        when(episodeRepository.save(any(Episode.class))).thenReturn(episode);

        EpisodeResponseDto result = episodeService.createEpisode(1L, requestDto);

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Первый выпуск");
        verify(episodeRepository).save(any(Episode.class));
    }

    @Test
    @DisplayName("Создание эпизода: ошибка если подкаст не существует")
    void createEpisode_whenPodcastNotFound_throwsException() {
        when(podcastRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> episodeService.createEpisode(999L, requestDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(episodeRepository, never()).save(any());
    }

    @Test
    @DisplayName("PUT эпизода: успешное обновление существующего")
    void putEpisode_whenFound_updates() {
        EpisodeRequestDto updateDto = EpisodeRequestDto.builder()
                .podcastId(1L)
                .episodeNumber(2)
                .title("Обновленный выпуск")
                .audioUrl("https://example.com/audio2.mp3")
                .durationSeconds(2000)
                .build();

        when(episodeRepository.findById(10L)).thenReturn(Optional.of(episode));
        when(episodeRepository.save(any(Episode.class))).thenAnswer(inv -> inv.getArgument(0));

        UpsertResult<EpisodeResponseDto> result = episodeService.putEpisode(10L, updateDto);

        assertThat(result.isCreated()).isFalse();
        assertThat(result.getData().getEpisodeNumber()).isEqualTo(2);
        assertThat(result.getData().getTitle()).isEqualTo("Обновленный выпуск");
        assertThat(result.getData().getDurationSeconds()).isEqualTo(2000);
        verify(episodeRepository).save(episode);
    }

    @Test
    @DisplayName("PUT эпизода: создание нового при отсутствии (isCreated = true, upsert)")
    void putEpisode_whenNotFound_creates() {
        Episode createdEpisode = Episode.builder()
                .id(999L)
                .podcast(podcast)
                .episodeNumber(1)
                .title("Новый эпизод")
                .audioUrl("https://example.com/new.mp3")
                .durationSeconds(1000)
                .build();

        when(episodeRepository.findById(999L))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(createdEpisode));
        when(podcastRepository.existsById(1L)).thenReturn(true);

        UpsertResult<EpisodeResponseDto> result = episodeService.putEpisode(999L, requestDto);

        assertThat(result.isCreated()).isTrue();
        assertThat(result.getData().getId()).isEqualTo(999L);
        verify(episodeRepository).upsertWithId(eq(999L), eq(1L), anyInt(), anyString(), anyString(), anyInt());
    }

    @Test
    @DisplayName("Удаление эпизода: успешное удаление и очистка комментариев")
    void deleteEpisode_whenFound_deletes() {
        when(episodeRepository.findById(10L)).thenReturn(Optional.of(episode));

        episodeService.deleteEpisode(10L);

        verify(episodeRepository).delete(episode);
        verify(commentRepository).deleteAllByContentTypeAndContentId("EPISODE", 10L);
    }

    @Test
    @DisplayName("Идемпотентное удаление эпизода: не падает если не найден")
    void deleteEpisode_whenNotFound_isIdempotent() {
        when(episodeRepository.findById(999L)).thenReturn(Optional.empty());

        episodeService.deleteEpisode(999L);

        verify(episodeRepository, never()).delete(any());
    }
}
