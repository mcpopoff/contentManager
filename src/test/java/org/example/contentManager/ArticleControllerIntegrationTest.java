package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.dto.ArticleUpdateRequestDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.repository.ArticleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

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
    @DisplayName("POST /api/v1/articles - Успешное создание статьи (201)")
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
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title", is("Интеграционный тест")))
                .andExpect(jsonPath("$.author", is("Тестировщик")));

        assertThat(articleRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("POST /api/v1/articles - Ошибка валидации при пустых полях (400)")
    void createArticle_withInvalidData_returnsBadRequest() throws Exception {
        ArticleRequestDto invalidDto = ArticleRequestDto.builder()
                .title("") // Пустой заголовок
                .content("")
                .author(null)
                .build();

        mockMvc.perform(post("/api/v1/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Ошибка валидации данных")))
                .andExpect(jsonPath("$.details", hasItem("Заголовок статьи обязателен")));
    }

    @Test
    @DisplayName("GET /api/v1/articles/{id} - Успешное получение по ID (200)")
    void getArticleById_whenExists_returnsArticle() throws Exception {
        Article saved = articleRepository.save(Article.builder()
                .title("Существующая статья")
                .content("Контент")
                .author("Автор")
                .publishedAt(Instant.now())
                .build());

        mockMvc.perform(get("/api/v1/articles/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(saved.getId().intValue())))
                .andExpect(jsonPath("$.title", is("Существующая статья")));
    }

    @Test
    @DisplayName("GET /api/v1/articles/{id} - 404 Not Found для несуществующего ID")
    void getArticleById_whenNotExists_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/articles/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Статья с id 99999 не найдена")));
    }

    @Test
    @DisplayName("PATCH /api/v1/articles/{id} - Успешное частичное обновление статьи (200)")
    void updateArticle_withValidData_returnsUpdated() throws Exception {
        Article saved = articleRepository.save(Article.builder()
                .title("Старый заголовок")
                .content("Старый контент")
                .author("Старый автор")
                .publishedAt(Instant.now())
                .build());

        ArticleUpdateRequestDto updateDto = ArticleUpdateRequestDto.builder()
                .title("Новый заголовок")
                .build(); // Частичное обновление: только заголовок

        mockMvc.perform(patch("/api/v1/articles/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Новый заголовок")))
                .andExpect(jsonPath("$.content", is("Старый контент")))
                .andExpect(jsonPath("$.author", is("Старый автор")));

        Article updated = articleRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("Новый заголовок");
        assertThat(updated.getContent()).isEqualTo("Старый контент");
        assertThat(updated.getPublishedAt().truncatedTo(java.time.temporal.ChronoUnit.MILLIS))
                .isEqualTo(saved.getPublishedAt().truncatedTo(java.time.temporal.ChronoUnit.MILLIS));
    }

    @Test
    @DisplayName("PATCH /api/v1/articles/{id} - 404 Not Found если ресурс отсутствует")
    void updateArticle_whenNotExists_returnsNotFound() throws Exception {
        ArticleUpdateRequestDto updateDto = ArticleUpdateRequestDto.builder()
                .title("Новая статья через PATCH")
                .content("Контент")
                .author("Тестер")
                .build();

        mockMvc.perform(patch("/api/v1/articles/8888")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", is("Статья с id 8888 не найдена")));

        assertThat(articleRepository.existsById(8888L)).isFalse();
    }

    @Test
    @DisplayName("DELETE /api/v1/articles/{id} - Успешное удаление статьи (204)")
    void deleteArticle_whenExists_returnsNoContent() throws Exception {
        Article saved = articleRepository.save(Article.builder()
                .title("Статья для удаления")
                .content("Контент")
                .author("Автор")
                .publishedAt(Instant.now())
                .build());

        mockMvc.perform(delete("/api/v1/articles/" + saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(articleRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    @DisplayName("DELETE /api/v1/articles/{id} - Идемпотентность (повторное удаление возвращает 204)")
    void deleteArticle_isIdempotent() throws Exception {
        mockMvc.perform(delete("/api/v1/articles/99999"))
                .andExpect(status().isNoContent());
    }
}
