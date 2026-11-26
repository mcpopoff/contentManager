package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.VideoRequestDto;
import org.example.contentManager.entity.Video;
import org.example.contentManager.repository.VideoRepository;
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
    void createVideo_withValidData_returnsCreated() throws Exception {
        VideoRequestDto requestDto = VideoRequestDto.builder()
                .title("Учебное видео")
                .url("https://example.com/video.mp4")
                .durationSeconds(120)
                .build();

        mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Учебное видео"));

        assertEquals(1, videoRepository.findAll().size());
    }

    @Test
    void createVideo_withInvalidData_returnsBadRequest() throws Exception {
        VideoRequestDto invalidDto = VideoRequestDto.builder()
                .title("")
                .url("")
                .durationSeconds(-10)
                .build();

        mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getVideoById_whenExists_returnsVideo() throws Exception {
        Video saved = videoRepository.save(Video.builder()
                .title("Существующее видео")
                .url("https://example.com/v.mp4")
                .durationSeconds(60)
                .build());

        mockMvc.perform(get("/api/v1/videos/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Существующее видео"));
    }

    @Test
    void getVideoById_whenNotExists_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/videos/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteVideo_whenExists_returnsNoContent() throws Exception {
        Video saved = videoRepository.save(Video.builder()
                .title("Видео для удаления")
                .url("https://example.com/del.mp4")
                .durationSeconds(90)
                .build());

        mockMvc.perform(delete("/api/v1/videos/" + saved.getId()))
                .andExpect(status().isNoContent());

        assertFalse(videoRepository.existsById(saved.getId()));
    }
}
