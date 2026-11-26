package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.EpisodeRequestDto;
import org.example.contentManager.dto.PodcastRequestDto;
import org.example.contentManager.entity.Podcast;
import org.example.contentManager.repository.PodcastRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PodcastControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Autowired
    private PodcastRepository podcastRepository;

    @BeforeEach
    void setUp() {
        podcastRepository.deleteAll();
    }

    @Test
    void createPodcast_withValidData_returnsCreated() throws Exception {
        PodcastRequestDto requestDto = PodcastRequestDto.builder()
                .title("Подкаст про Java")
                .build();

        mockMvc.perform(post("/api/v1/podcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Подкаст про Java"));

        assertEquals(1, podcastRepository.findAll().size());
    }

    @Test
    void createPodcast_withInvalidData_returnsBadRequest() throws Exception {
        PodcastRequestDto invalidDto = PodcastRequestDto.builder()
                .title("")
                .build();

        mockMvc.perform(post("/api/v1/podcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPodcastById_whenExists_returnsPodcast() throws Exception {
        Podcast saved = podcastRepository.save(Podcast.builder()
                .title("Существующий подкаст")
                .build());

        mockMvc.perform(get("/api/v1/podcasts/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Существующий подкаст"));
    }

    @Test
    void getPodcastById_whenNotExists_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/podcasts/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addEpisodeToPodcast_returnsCreated() throws Exception {
        Podcast saved = podcastRepository.save(Podcast.builder()
                .title("Подкаст с эпизодом")
                .build());

        EpisodeRequestDto episodeDto = EpisodeRequestDto.builder()
                .episodeNumber(1)
                .title("Первый выпуск")
                .audioUrl("https://example.com/ep1.mp3")
                .durationSeconds(600)
                .build();

        mockMvc.perform(post("/api/v1/podcasts/" + saved.getId() + "/episodes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(episodeDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Первый выпуск"));
    }

    @Test
    void deletePodcast_whenExists_returnsNoContent() throws Exception {
        Podcast saved = podcastRepository.save(Podcast.builder()
                .title("Подкаст для удаления")
                .build());

        mockMvc.perform(delete("/api/v1/podcasts/" + saved.getId()))
                .andExpect(status().isNoContent());

        assertFalse(podcastRepository.existsById(saved.getId()));
    }
}
