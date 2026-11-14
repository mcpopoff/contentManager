package org.example.contentManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.contentManager.dto.ArticleRequestDto;
import org.example.contentManager.entity.Article;
import org.example.contentManager.repository.ArticleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
                .publishedAt(Instant.parse("2026-11-14T10:00:00Z"))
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
                .publishedAt(null)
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
    @DisplayName("PUT /api/v1/articles/{id} - Успешное обновление статьи (200)")
    void updateArticle_withValidData_returnsUpdated() throws Exception {
        Article saved = articleRepository.save(Article.builder()
                .title("Старый заголовок")
                .content("Старый контент")
                .author("Старый автор")
                .publishedAt(Instant.now())
                .build());

        ArticleRequestDto updateDto = ArticleRequestDto.builder()
                .title("Новый заголовок")
                .content("Новый контент")
                .author("Новый автор")
                .publishedAt(Instant.parse("2026-11-14T11:00:00Z"))
                .build();

        mockMvc.perform(put("/api/v1/articles/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Новый заголовок")))
                .andExpect(jsonPath("$.author", is("Новый автор")));

        Article updated = articleRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("Новый заголовок");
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
    @DisplayName("PUT /api/v1/articles/{id} - Создание статьи при отсутствии ресурса (201, upsert)")
    void putArticle_whenNotExists_createsAndReturns201() throws Exception {
        ArticleRequestDto newDto = ArticleRequestDto.builder()
                .title("Новая статья через PUT")
                .content("Контент созданный через PUT запрос")
                .author("Тестер")
                .publishedAt(Instant.parse("2026-11-14T12:00:00Z"))
                .build();

        mockMvc.perform(put("/api/v1/articles/8888")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(8888)))
                .andExpect(jsonPath("$.title", is("Новая статья через PUT")));

        assertThat(articleRepository.existsById(8888L)).isTrue();
    }

    @Test
    @DisplayName("DELETE /api/v1/articles/{id} - Идемпотентность (повторное удаление возвращает 204)")
    void deleteArticle_isIdempotent() throws Exception {
        mockMvc.perform(delete("/api/v1/articles/99999"))
                .andExpect(status().isNoContent());
    }
}
