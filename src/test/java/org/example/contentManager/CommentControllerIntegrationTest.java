package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.CommentReplyRequestDto;
import org.example.contentManager.dto.CommentRequestDto;
import org.example.contentManager.repository.CommentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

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
class CommentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Autowired
    private CommentRepository commentRepository;

    @BeforeEach
    void setUp() {
        commentRepository.deleteAll();
    }

    @Test
    @DisplayName("MongoDB: Создание комментария, добавление вложенного ответа и получение дерева")
    void commentLifecycle_createReplyAndTree() throws Exception {
        // 1. Создаем корневой комментарий с гибкими метаданными
        CommentRequestDto commentDto = CommentRequestDto.builder()
                .contentId(101L)
                .contentType("ARTICLE")
                .author("Алексей")
                .text("Отличный материал по архитектуре!")
                .metadata(Map.of("rating", 5, "device", "mobile"))
                .build();

        String rootResponse = mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(commentDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.contentId", is(101)))
                .andExpect(jsonPath("$.author", is("Алексей")))
                .andExpect(jsonPath("$.metadata.device", is("mobile")))
                .andReturn().getResponse().getContentAsString();

        String commentId = objectMapper.readTree(rootResponse).get("id").asText();

        // 2. Добавляем вложенный ответ на этот комментарий
        CommentReplyRequestDto replyDto = CommentReplyRequestDto.builder()
                .author("Мария")
                .text("Полностью согласна, особенно про Flyway.")
                .metadata(Map.of("device", "desktop"))
                .build();

        mockMvc.perform(post("/api/v1/comments/" + commentId + "/replies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(replyDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentCommentId", is(commentId)))
                .andExpect(jsonPath("$.author", is("Мария")));

        // 3. Получаем дерево комментариев для этого материала только по contentId
        mockMvc.perform(get("/api/v1/comments/tree")
                        .param("contentId", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(commentId)))
                .andExpect(jsonPath("$[0].replies", hasSize(1)))
                .andExpect(jsonPath("$[0].replies[0].author", is("Мария")));

        // 3.1 Получаем сам комментарий без ответов
        mockMvc.perform(get("/api/v1/comments/" + commentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(commentId)))
                .andExpect(jsonPath("$.replies", hasSize(0)));

        // 3.2 Получаем конкретный комментарий с вложенными ответами
        mockMvc.perform(get("/api/v1/comments/" + commentId + "/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(commentId)))
                .andExpect(jsonPath("$.replies", hasSize(1)))
                .andExpect(jsonPath("$.replies[0].author", is("Мария")));

        // 4. Удаляем комментарий
        mockMvc.perform(delete("/api/v1/comments/" + commentId))
                .andExpect(status().isNoContent());

        assertThat(commentRepository.findAll()).isEmpty();
    }
}
