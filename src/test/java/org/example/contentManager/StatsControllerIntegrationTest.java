package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.RecordViewRequestDto;
import org.example.contentManager.service.ContentStatsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class StatsControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Autowired
    private ContentStatsService contentStatsService;

    @BeforeEach
    void setUp() {
        contentStatsService.clearAllStats();
    }

    @Test
    @DisplayName("Redis: Фиксация просмотров и расчет рейтинга популярности")
    void recordViews_andGetPopularRanking() throws Exception {
        RecordViewRequestDto viewDto = RecordViewRequestDto.builder()
                .contentType("ARTICLE")
                .contentId(42L)
                .build();

        // 1. Фиксируем два просмотра
        mockMvc.perform(post("/api/v1/stats/views")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(viewDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentType", is("ARTICLE")))
                .andExpect(jsonPath("$.contentId", is(42)))
                .andExpect(jsonPath("$.totalViews", is(1)));

        mockMvc.perform(post("/api/v1/stats/views")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(viewDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalViews", is(2)));

        // 2. Запрашиваем рейтинг популярного
        mockMvc.perform(get("/api/v1/stats/popular")
                        .param("limit", "10")
                        .param("window", "hour"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contentType", is("ARTICLE")))
                .andExpect(jsonPath("$[0].contentId", is(42)))
                .andExpect(jsonPath("$[0].views", greaterThanOrEqualTo(2)));
    }
}
