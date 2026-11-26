package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.repository.ArticleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ArticleControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Autowired
    private ArticleRepository articleRepository;

    @BeforeEach
    void setUp() {
        articleRepository.deleteAll();
    }

    @Test
    void createArticle_withValidData_returnsCreated() throws Exception {
        ArticleRequestDto requestDto = ArticleRequestDto.builder()
                .title("Интеграционный тест")
                .content("Тестирование Spring Boot с базой данных")
                .author("Тестировщик")
                .build();

        mockMvc.perform(post("/api/v1/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Интеграционный тест"));

        assertEquals(1, articleRepository.findAll().size());
    }

    @Test
    void createArticle_withInvalidData_returnsBadRequest() throws Exception {
        ArticleRequestDto invalidDto = ArticleRequestDto.builder()
                .title("")
                .content("")
                .author(null)
                .build();

        mockMvc.perform(post("/api/v1/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getArticleById_whenExists_returnsArticle() throws Exception {
        Article saved = articleRepository.save(Article.builder()
                .title("Существующая статья")
                .content("Контент")
                .author("Автор")
                .publishedAt(Instant.now())
                .build());

        mockMvc.perform(get("/api/v1/articles/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Существующая статья"));
    }

    @Test
    void getArticleById_whenNotExists_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/articles/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteArticle_whenExists_returnsNoContent() throws Exception {
        Article saved = articleRepository.save(Article.builder()
                .title("Статья для удаления")
                .content("Контент")
                .author("Автор")
                .publishedAt(Instant.now())
                .build());

        mockMvc.perform(delete("/api/v1/articles/" + saved.getId()))
                .andExpect(status().isNoContent());

        assertFalse(articleRepository.existsById(saved.getId()));
    }
}
