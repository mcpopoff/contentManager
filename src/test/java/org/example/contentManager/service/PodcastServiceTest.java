package org.example.contentManager.service;

import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.dto.PodcastResponseDto;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PodcastServiceTest {

    @Mock
    private PodcastRepository podcastRepository;

    @InjectMocks
    private PodcastService podcastService;

    private Podcast podcast;
    private Episode episode;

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
                .title("Episode 1")
                .audioUrl("https://example.com/ep1.mp3")
                .durationSeconds(1200)
                .build();

        podcast.getEpisodes().add(episode);
    }

    @Test
    @DisplayName("Получение всех подкастов: возвращает список")
    void getAllPodcasts_returnsList() {
        when(podcastRepository.findAll()).thenReturn(List.of(podcast));

        List<PodcastResponseDto> result = podcastService.getAllPodcasts();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Tech Talk");
        assertThat(result.get(0).getEpisodes()).hasSize(1);
        verify(podcastRepository).findAll();
    }

    @Test
    @DisplayName("Получение подкаста по ID: успешный возврат вместе с эпизодами")
    void getPodcastById_whenFound_returnsWithEpisodes() {
        when(podcastRepository.findWithEpisodesById(1L)).thenReturn(Optional.of(podcast));

        PodcastResponseDto result = podcastService.getPodcastById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getEpisodes()).hasSize(1);
        assertThat(result.getEpisodes().get(0).getTitle()).isEqualTo("Episode 1");
        verify(podcastRepository).findWithEpisodesById(1L);
    }

    @Test
    @DisplayName("Получение подкаста по ID: исключение если не найден")
    void getPodcastById_whenNotFound_throwsException() {
        when(podcastRepository.findWithEpisodesById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.getPodcastById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(podcastRepository).findWithEpisodesById(999L);
    }

    @Test
    @DisplayName("Создание подкаста: сохранение и возврат DTO")
    void createPodcast_savesAndReturnsDto() {
        PodcastRequestDto dto = new PodcastRequestDto("Новый подкаст");
        Podcast savedPodcast = Podcast.builder().id(2L).title("Новый подкаст").build();

        when(podcastRepository.save(any(Podcast.class))).thenReturn(savedPodcast);

        PodcastResponseDto result = podcastService.createPodcast(dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getTitle()).isEqualTo("Новый подкаст");
        verify(podcastRepository).save(any(Podcast.class));
    }

    @Test
    @DisplayName("Обновление подкаста: успешное изменение названия")
    void updatePodcast_whenFound_updates() {
        PodcastRequestDto updateDto = new PodcastRequestDto("Обновленное название");

        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));
        when(podcastRepository.save(any(Podcast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PodcastResponseDto result = podcastService.updatePodcast(1L, updateDto);

        assertThat(result.getTitle()).isEqualTo("Обновленное название");
        verify(podcastRepository).save(podcast);
    }

    @Test
    @DisplayName("Удаление подкаста: успешное удаление")
    void deletePodcast_whenFound_deletes() {
        when(podcastRepository.existsById(1L)).thenReturn(true);

        podcastService.deletePodcast(1L);

        verify(podcastRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Удаление подкаста: исключение если не найден")
    void deletePodcast_whenNotFound_throwsException() {
        when(podcastRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> podcastService.deletePodcast(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(podcastRepository, never()).deleteById(any());
    }
}
