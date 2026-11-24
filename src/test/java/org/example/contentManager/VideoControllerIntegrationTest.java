package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.dto.VideoUpdateRequestDto;
import org.example.contentManager.entity.Video;
import org.example.contentManager.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VideoControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Autowired
    private VideoRepository videoRepository;

    @BeforeEach
    void setUp() {
        videoRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /api/v1/videos - Создание видео и GET /api/v1/videos/{id}")
    void createAndGetVideo_success() throws Exception {
        VideoRequestDto requestDto = VideoRequestDto.builder()
                .title("Видеоурок по базам данных")
                .url("https://videos.example.com/db.mp4")
                .durationSeconds(7200)
                .build();

        String response = mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title", is("Видеоурок по базам данных")))
                .andExpect(jsonPath("$.durationSeconds", is(7200)))
                .andReturn().getResponse().getContentAsString();

        Long videoId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/api/v1/videos/" + videoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(videoId.intValue())))
                .andExpect(jsonPath("$.title", is("Видеоурок по базам данных")));
    }

    @Test
    @DisplayName("POST /api/v1/videos - Ошибка валидации при неположительной длительности")
    void createVideo_withNegativeDuration_returnsBadRequest() throws Exception {
        VideoRequestDto invalidDto = VideoRequestDto.builder()
                .title("Видео с ошибкой")
                .url("https://videos.example.com/err.mp4")
                .durationSeconds(-10)
                .build();

        mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.details", hasItem("Длительность должна быть положительным числом")));
    }

    @Test
    @DisplayName("PATCH /api/v1/videos/{id} - Частичное обновление видео")
    void updateVideo_success() throws Exception {
        Video video = videoRepository.save(Video.builder()
                .title("Старое видео")
                .url("https://videos.example.com/old.mp4")
                .durationSeconds(100)
                .build());

        VideoUpdateRequestDto updateDto = VideoUpdateRequestDto.builder()
                .title("Обновленное видео")
                .durationSeconds(200)
                .build(); // url не передается, остается старым

        mockMvc.perform(patch("/api/v1/videos/" + video.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Обновленное видео")))
                .andExpect(jsonPath("$.url", is("https://videos.example.com/old.mp4")))
                .andExpect(jsonPath("$.durationSeconds", is(200)));
    }

    @Test
    @DisplayName("PATCH /api/v1/videos/{id} - 404 Not Found если видео отсутствует")
    void updateVideo_whenNotExists_returnsNotFound() throws Exception {
        VideoUpdateRequestDto newDto = VideoUpdateRequestDto.builder()
                .title("Видео через PATCH")
                .url("https://videos.example.com/patch.mp4")
                .durationSeconds(500)
                .build();

        mockMvc.perform(patch("/api/v1/videos/7777")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Видео с id 7777 не найдено")));

        assertThat(videoRepository.existsById(7777L)).isFalse();
    }

    @Test
    @DisplayName("DELETE /api/v1/videos/{id} - Удаление видео")
    void deleteVideo_success() throws Exception {
        Video video = videoRepository.save(Video.builder()
                .title("Видео на удаление")
                .url("https://videos.example.com/del.mp4")
                .durationSeconds(100)
                .build());

        mockMvc.perform(delete("/api/v1/videos/" + video.getId()))
                .andExpect(status().isNoContent());

        assertThat(videoRepository.existsById(video.getId())).isFalse();
    }
}
