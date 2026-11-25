package org.example.contentManager.service;

import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.dto.PodcastResponseDto;
import org.example.contentManager.dto.PodcastShortResponseDto;
import org.example.contentManager.dto.PodcastUpdateRequestDto;
import org.example.contentManager.entity.Episode;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.exception.ResourceNotFoundException;
import org.example.contentManager.repository.CommentRepository;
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
@DisplayName("Модульные тесты PodcastService")
class PodcastServiceTest {

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ContentStatsService contentStatsService;

    @InjectMocks
    private PodcastService podcastService;

    private Podcast podcast;
    private Episode episode1;

    @BeforeEach
    void setUp() {
        podcast = Podcast.builder()
                .id(1L)
                .title("IT Разговоры")
                .episodes(new ArrayList<>())
                .build();

        episode1 = Episode.builder()
                .id(10L)
                .podcast(podcast)
                .episodeNumber(1)
                .title("Выпуск 1")
                .audioUrl("https://example.com/audio1.mp3")
                .durationSeconds(3600)
                .build();

        podcast.getEpisodes().add(episode1);
    }

    @Test
    @DisplayName("Получение всех подкастов: возвращает список DTO с эпизодами")
    void getAllPodcasts_returnsList() {
        when(podcastRepository.findAll()).thenReturn(List.of(podcast));

        List<PodcastResponseDto> result = podcastService.getAllPodcasts();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("IT Разговоры");
        assertThat(result.get(0).getEpisodes()).hasSize(1);
        verify(podcastRepository).findAll();
    }

    @Test
    @DisplayName("Получение всех подкастов без эпизодов: возвращает краткий список DTO")
    void getAllPodcastsWithoutEpisodes_returnsShortList() {
        when(podcastRepository.findAll()).thenReturn(List.of(podcast));

        List<PodcastShortResponseDto> result = podcastService.getAllPodcastsWithoutEpisodes();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getTitle()).isEqualTo("IT Разговоры");
        verify(podcastRepository).findAll();
    }

    @Test
    @DisplayName("Получение подкаста по ID без эпизодов: успешный возврат краткого DTO и учет просмотра")
    void getPodcastWithoutEpisodesById_whenFound_returnsShortDto() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        PodcastShortResponseDto result = podcastService.getPodcastWithoutEpisodesById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("IT Разговоры");
        verify(podcastRepository).findById(1L);
        verify(contentStatsService).recordView("PODCAST", 1L);
    }

    @Test
    @DisplayName("Получение подкаста по ID без эпизодов: выброс исключения, если не найден")
    void getPodcastWithoutEpisodesById_whenNotFound_throwsException() {
        when(podcastRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.getPodcastWithoutEpisodesById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(podcastRepository).findById(999L);
    }

    @Test
    @DisplayName("Получение подкаста по ID: успешный возврат DTO и учет просмотра")
    void getPodcastById_whenFound_returnsDto() {
        when(podcastRepository.findWithEpisodesById(1L)).thenReturn(Optional.of(podcast));

        PodcastResponseDto result = podcastService.getPodcastById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("IT Разговоры");
        verify(podcastRepository).findWithEpisodesById(1L);
        verify(contentStatsService).recordView("PODCAST", 1L);
    }

    @Test
    @DisplayName("Получение подкаста по ID: выброс исключения, если не найден")
    void getPodcastById_whenNotFound_throwsException() {
        when(podcastRepository.findWithEpisodesById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.getPodcastById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(podcastRepository).findWithEpisodesById(999L);
    }

    @Test
    @DisplayName("Создание подкаста: успешное сохранение и возврат DTO")
    void createPodcast_validDto_savesAndReturnsDto() {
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
    @DisplayName("PATCH подкаста: успешное изменение названия")
    void updatePodcast_whenFound_updates() {
        PodcastUpdateRequestDto updateDto = new PodcastUpdateRequestDto("Обновленное название");

        when(podcastRepository.findWithEpisodesById(1L)).thenReturn(Optional.of(podcast));
        when(podcastRepository.save(any(Podcast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PodcastResponseDto result = podcastService.updatePodcast(1L, updateDto);

        assertThat(result.getTitle()).isEqualTo("Обновленное название");
        verify(podcastRepository).save(podcast);
    }

    @Test
    @DisplayName("PATCH подкаста: выброс 404 если подкаст не найден")
    void updatePodcast_whenNotFound_throwsException() {
        PodcastUpdateRequestDto newDto = new PodcastUpdateRequestDto("Новый бренд подкаст");

        when(podcastRepository.findWithEpisodesById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.updatePodcast(999L, newDto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Подкаст с id 999 не найден");

        verify(podcastRepository, never()).save(any());
    }

    @Test
    @DisplayName("Удаление подкаста: успешное удаление и очистка комментариев")
    void deletePodcast_whenFound_deletes() {
        when(podcastRepository.existsById(1L)).thenReturn(true);

        podcastService.deletePodcast(1L);

        verify(podcastRepository).deleteById(1L);
        verify(commentRepository).deleteAllByContentId(1L);
    }

    @Test
    @DisplayName("Идемпотентное удаление подкаста: не падает, если объект отсутствует")
    void deletePodcast_whenNotFound_isIdempotent() {
        when(podcastRepository.existsById(999L)).thenReturn(false);

        podcastService.deletePodcast(999L);

        verify(podcastRepository, never()).deleteById(anyLong());
    }
}
