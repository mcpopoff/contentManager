package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PodcastAndEpisodeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Autowired
    private PodcastRepository podcastRepository;

    @Autowired
    private EpisodeRepository episodeRepository;

    @BeforeEach
    void setUp() {
        episodeRepository.deleteAll();
        podcastRepository.deleteAll();
    }

    @Test
    @DisplayName("Создание подкаста, добавление эпизода и получение подкаста со списком эпизодов")
    void createPodcast_thenAddEpisode_thenGetPodcastWithEpisodes() throws Exception {
        // 1. Создаем подкаст
        PodcastRequestDto podcastDto = new PodcastRequestDto("Архитектура в деталях");

        String podcastResponse = mockMvc.perform(post("/api/v1/podcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(podcastDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title", is("Архитектура в деталях")))
                .andReturn().getResponse().getContentAsString();

        Long podcastId = objectMapper.readTree(podcastResponse).get("id").asLong();

        // 2. Добавляем эпизод к подкасту
        EpisodeRequestDto episodeDto = EpisodeRequestDto.builder()
                .episodeNumber(1)
                .title("Паттерны проектирования")
                .audioUrl("https://media.example.com/audio/ep1.mp3")
                .durationSeconds(3600)
                .build();

        mockMvc.perform(post("/api/v1/podcasts/" + podcastId + "/episodes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(episodeDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.podcastId", is(podcastId.intValue())))
                .andExpect(jsonPath("$.title", is("Паттерны проектирования")))
                .andExpect(jsonPath("$.durationSeconds", is(3600)));

        // 3. Запрашиваем подкаст по ID - должен содержать созданный эпизод
        mockMvc.perform(get("/api/v1/podcasts/" + podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(podcastId.intValue())))
                .andExpect(jsonPath("$.episodes", hasSize(1)))
                .andExpect(jsonPath("$.episodes[0].title", is("Паттерны проектирования")));

        // 4. Запрашиваем список и конкретный подкаст без эпизодов
        mockMvc.perform(get("/api/v1/podcasts/short"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(podcastId.intValue())))
                .andExpect(jsonPath("$[0].title", is("Архитектура в деталях")))
                .andExpect(jsonPath("$[0].episodes").doesNotExist());

        mockMvc.perform(get("/api/v1/podcasts/" + podcastId + "/short"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(podcastId.intValue())))
                .andExpect(jsonPath("$.title", is("Архитектура в деталях")))
                .andExpect(jsonPath("$.episodes").doesNotExist());
    }

    @Test
    @DisplayName("Каскадное удаление подкаста: удаление подкаста также удаляет все его эпизоды")
    void cascadeDeletePodcast_removesEpisodes() throws Exception {
        Podcast podcast = podcastRepository.save(Podcast.builder()
                .title("Подкаст для удаления")
                .build());

        EpisodeRequestDto episodeDto = EpisodeRequestDto.builder()
                .episodeNumber(1)
                .title("Эпизод 1")
                .audioUrl("https://media.example.com/ep1.mp3")
                .durationSeconds(1200)
                .build();

        String episodeResponse = mockMvc.perform(post("/api/v1/podcasts/" + podcast.getId() + "/episodes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(episodeDto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long episodeId = objectMapper.readTree(episodeResponse).get("id").asLong();
        assertThat(episodeRepository.existsById(episodeId)).isTrue();

        // Удаляем подкаст
        mockMvc.perform(delete("/api/v1/podcasts/" + podcast.getId()))
                .andExpect(status().isNoContent());

        // Проверяем, что подкаст и его эпизод удалены
        assertThat(podcastRepository.existsById(podcast.getId())).isFalse();
        assertThat(episodeRepository.existsById(episodeId)).isFalse();
    }

    @Test
    @DisplayName("Добавление эпизода к несуществующему подкасту возвращает 404")
    void addEpisode_toNonExistentPodcast_returnsNotFound() throws Exception {
        EpisodeRequestDto episodeDto = EpisodeRequestDto.builder()
                .episodeNumber(1)
                .title("Эпизод")
                .audioUrl("https://media.example.com/ep.mp3")
                .durationSeconds(500)
                .build();

        mockMvc.perform(post("/api/v1/podcasts/99999/episodes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(episodeDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Подкаст с id 99999 не найден")));
    }
}
