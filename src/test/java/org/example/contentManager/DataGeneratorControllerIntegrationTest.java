package org.example.contentManager;

import org.example.contentManager.repository.ArticleRepository;
import org.example.contentManager.repository.EpisodeRepository;
import org.example.contentManager.repository.PodcastRepository;
import org.example.contentManager.repository.VideoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("staging")
class DataGeneratorControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private PodcastRepository podcastRepository;

    @Autowired
    private EpisodeRepository episodeRepository;

    @Test
    @DisplayName("DataGenerator API: Генерация тестовых данных и последующая полная очистка")
    void testSeedAndClearData() throws Exception {
        // 1. Очищаем перед тестом
        mockMvc.perform(delete("/api/v1/data-generator/clear"))
                .andExpect(status().isOk());

        // 2. Вызываем генерацию данных
        mockMvc.perform(post("/api/v1/data-generator/seed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.articlesCount", is(10)))
                .andExpect(jsonPath("$.videosCount", is(10)))
                .andExpect(jsonPath("$.podcastsCount", is(10)));

        assertThat(articleRepository.count()).isEqualTo(10);
        assertThat(videoRepository.count()).isEqualTo(10);
        assertThat(podcastRepository.count()).isEqualTo(10);
        assertThat(episodeRepository.count()).isGreaterThanOrEqualTo(20);

        // 3. Вызываем полную очистку данных
        mockMvc.perform(delete("/api/v1/data-generator/clear"))
                .andExpect(status().isOk());

        assertThat(articleRepository.count()).isZero();
        assertThat(videoRepository.count()).isZero();
        assertThat(podcastRepository.count()).isZero();
        assertThat(episodeRepository.count()).isZero();
    }
}
