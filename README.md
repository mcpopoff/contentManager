# Система управления контентом для мультиформатного медиапортала (Content Manager)

Итоговый проект по разработке бэкенд-приложения на **Java 21** и **Spring Boot** с использованием **PostgreSQL**, **Flyway**, **MongoDB**, **Redis**, **Docker Compose** и **Swagger/OpenAPI**.

---

## 📌 Описание проекта

Приложение представляет собой RESTful API для медиапортала, поддерживающее управление контентом, древовидными комментариями, кэшированием и популярностью:
1. **Статьи (Articles)**: заголовок, текст, автор, дата публикации.
2. **Видео (Videos)**: заголовок, URL видеофайла, длительность в секундах.
3. **Подкасты и эпизоды (Podcasts & Episodes)**:
   - **Подкаст**: заголовок, список эпизодов.
   - **Эпизод подкаста**: номер выпуска, заголовок, URL аудиозаписи, длительность в секундах, связь `episode.podcast_id` с каскадным удалением.
4. **Комментарии в MongoDB**:
   - Хранение комментариев, связанных с идентификатором контента (`contentId`).
   - Поддержка вложенных ответов и получение иерархического дерева комментариев для выбранного контента.
   - Гибкая схема документов (MongoDB Schemaless): поддержка произвольных метаданных (`rating`, `device`, `tags`, `pinned`, `badges`).
5. **Рейтинг популярного контента и кэширование в Redis**:
   - Сбор статистики просмотров и расчет рейтинга через **Redis Sorted Sets** (`ZSET`): топ-10 материалов за текущий час (`content:views:hour:YYYYMMDDHH`) и за все время (`content:views:total`).
   - Быстрый доступ к данным через Spring Cache (`@Cacheable`) с хранением сериализованного JSON в Redis и своевременной инвалидацией (`@CacheEvict`) при обновлении (`PUT`) и удалении (`DELETE`).
6. **Генерация тестовых данных для профиля Staging**:
   - Контроллер `DataGeneratorController` (активен только в профиле `staging`).
   - Генерация сбалансированных тестовых данных (по 10 статей, видео и подкастов, для каждого подкаста от 2 до 7 эпизодов, комментарии в MongoDB и просмотры в Redis).
   - Полная очистка БД PostgreSQL, MongoDB и кэшей Redis одной командой.

---

## 🛠 Технологический стек

- **Язык**: Java 21
- **Фреймворк**: Spring Boot (Spring WebMvc, Spring Data JPA, Spring Data MongoDB, Spring Data Redis, Spring Cache, Spring Validation)
- **Реляционная БД**: PostgreSQL 16 (с миграциями Flyway)
- **Документная БД**: MongoDB 7.0 (хранение и сборка дерева комментариев)
- **Кэш и In-Memory структура**: Redis 7 (Sorted Sets для топа просмотров + кэш `@Cacheable`)
- **Документация**: Springdoc OpenAPI / Swagger UI (OpenAPI 3.0)
- **Контейнеризация**: Docker & Docker Compose (мультистейдж сборка Eclipse Temurin 21)
- **Тестирование**: JUnit 5, Mockito, MockMvc, AssertJ (**64 теста: модульные и интеграционные**)
- **Логирование**: SLF4J / Logback (логирование всех входящих REST-запросов и параметров)
- **Сборщик**: Apache Maven (Maven Wrapper 3.9.9)

---

## ⚙️ Конфигурация и профили Spring

Все настройки приложения вынесены в **единый файл** `application.yaml`, а параметры конфигурируются через переменные окружения:

- **Профиль по умолчанию**: `staging` (`spring.profiles.active: ${APP_PROFILE:staging}`).
- **Уровень логирования**: передается через переменную окружения `LOG_LEVEL` (по умолчанию `DEBUG` для приложения и `INFO` для `ROOT_LOG_LEVEL`).
- **Вывод SQL-запросов**: передается через переменную `SHOW_SQL` (по умолчанию `false`).
- **Контроллер генератора данных `DataGeneratorController`**: аннотирован `@Profile("staging")` и доступен только при активном профиле `staging`. В профиле `production` эндпоинты генерации и очистки недоступны.

### Переключение профиля и уровня логирования:
- **В `compose.yaml`**:
  ```yaml
  environment:
    SPRING_PROFILES_ACTIVE: staging   # или production
    LOG_LEVEL: DEBUG                  # или INFO / WARN / ERROR
    SHOW_SQL: "false"
  ```
- **При запуске через Maven**:
  ```bash
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=production
  ```

---

## 🔄 Идемпотентность API методов и соглашение PUT

В соответствии с RFC 7231 / RFC 9110:
- **`GET`**: безопасный и идемпотентный метод чтения.
- **`PUT` (`putArticle`, `putVideo`, `putPodcast`, `putEpisode`)**:
  - Реализует семантику **UPSERT**:
    - Если ресурс с переданным `ID` существует — обновляет его поля и возвращает **`200 OK`**.
    - Если ресурс с переданным `ID` отсутствует — создает новый ресурс с данным `ID` и возвращает **`201 Created`**.
  - Повторный вызов PUT с тем же телом не меняет состояние сервера и возвращает одинаковый результат (100% идемпотентность).
- **`DELETE`**:
  - Идемпотентный метод: при удалении существующего ресурса он удаляется, а при повторном вызове сервер возвращает **`204 No Content`** без ошибки 404, так как желаемое состояние (отсутствие ресурса) уже достигнуто.

---

## 🛡 Валидация входных данных и обработка ошибок

- Валидация входных данных строго вынесена в **Request DTO** классы с использованием Jakarta Validation:
  - `@NotBlank`, `@Size(max = ...)` для текстовых полей;
  - `@NotNull`, `@Positive` для идентификаторов, номеров эпизодов и длительностей;
  - `@PastOrPresent` для даты публикации статей;
  - Активируется аннотацией `@Valid` на параметрах `@RequestBody` во всех контроллерах.
- **Централизованный `GlobalExceptionHandler`**:
  - Возвращает единообразный DTO `ErrorResponseDto`: `timestamp`, `status`, `error`, `message`, `path`, `details`.
  - При ошибках валидации возвращает **`400 Bad Request`** со списком некорректных полей в `details`.
  - При запросе несуществующего ресурса через GET возвращает **`404 Not Found`**.
  - При непредвиденных исключениях возвращает **`500 Internal Server Error`**.

---

## 📋 Требования к окружению

- **Docker** (версия 24+) и **Docker Compose** (версия 2.20+)
- *(Опционально для сборки без Docker)*: **JDK 21**

---

## 🚀 Запуск приложения одной командой

Все компоненты (**PostgreSQL**, **MongoDB**, **Redis**, **App**) запускаются одной командой:

```bash
docker compose up --build -d
```

После старта контейнеров доступны:
- **Базовый адрес API**: `http://localhost:8080`
- **Документация Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI спецификация (JSON)**: `http://localhost:8080/v3/api-docs`

---

## 🛑 Остановка приложения

Для остановки контейнеров и очистки томов:

```bash
docker compose down -v
```

---

## 🧪 Автоматические тесты

В проекте реализовано **64 автоматических теста**:
- Модульные тесты сервисов с Mockito:
  - `ArticleServiceTest` (8 тестов)
  - `VideoServiceTest` (7 тестов)
  - `PodcastServiceTest` (7 тестов)
  - `EpisodeServiceTest` (9 тестов)
  - `CommentServiceTest` (5 тестов — MongoDB)
  - `ContentStatsServiceTest` (3 теста — Redis)
  - `DataGeneratorServiceTest` (2 теста — Data Generator)
- Интеграционные тесты с MockMvc и реальными базами данных:
  - `ArticleControllerIntegrationTest` (8 тестов — CRUD, upsert PUT, идемпотентный DELETE, 400, 404)
  - `VideoControllerIntegrationTest` (5 тестов — CRUD, upsert PUT, идемпотентный DELETE, валидация)
  - `PodcastAndEpisodeIntegrationTest` (3 теста — подкасты, эпизоды, каскадное удаление)
  - `CommentControllerIntegrationTest` (1 комплексный тест — создание, вложенные ответы, дерево, удаление)
  - `StatsControllerIntegrationTest` (1 тест — фиксация просмотров, топ-рейтинг в Redis)
  - `DataGeneratorControllerIntegrationTest` (1 тест — полный цикл seed & clear)
  - `ContentManagerApplicationTests` (1 тест — поднятие контекста Spring Boot)

Запуск тестов:
```powershell
# Windows
.\mvnw.cmd test

# Linux / macOS
./mvnw test
```

---

## 📬 Postman-коллекция

В репозитории подготовлена полная коллекция запросов:
📁 [`postman/content_manager_api.postman_collection.json`](file:///f:/urfu/1/java/contentManager/postman/content_manager_api.postman_collection.json)

Содержит папки:
1. `0. Генерация данных (Data Generator)` (seed и clear)
2. `1. Статьи (Articles)` (CRUD, PUT upsert, DELETE)
3. `2. Видео (Videos)` (CRUD, PUT upsert, DELETE)
4. `3. Подкасты и эпизоды (Podcasts & Episodes)` (CRUD, каскадное удаление)
5. `4. Комментарии MongoDB (Comments)` (корневой комментарий, вложенные ответы, получение дерева по contentId, гибкие метаданные)
6. `5. Статистика и рейтинг Redis (Stats & Popular)` (фиксация просмотров, топ за час, топ за все время)
7. `6. Ошибки и валидация (Negative cases)` (400 validation, 404 not found)

---

## 🎬 Демонстрационный сценарий (cURL)

После запуска приложения выполните пошаговый демонстрационный сценарий:

### Шаг 1. Наполнение БД тестовыми данными (Data Generator)
```bash
curl -X POST http://localhost:8080/api/v1/data-generator/seed
```
*Ответ: сгенерировано 10 статей, 10 видео, 10 подкастов (с 2-7 эпизодами каждый), 20 комментариев в MongoDB и просмотры в Redis.*

### Шаг 2. Получение рейтинга популярного контента из Redis (Топ за час)
```bash
curl -s "http://localhost:8080/api/v1/stats/popular?limit=5&window=hour"
```

### Шаг 3. Получение дерева комментариев из MongoDB для материала #1
```bash
curl -s "http://localhost:8080/api/v1/comments/tree?contentId=1"
```

### Шаг 4. Добавление вложенного ответа на комментарий (MongoDB)
```bash
curl -X POST http://localhost:8080/api/v1/comments/ROOT_COMMENT_ID/replies \
  -H "Content-Type: application/json" \
  -d '{
    "author": "Анна",
    "text": "Отличное дополнение к материалу!",
    "metadata": {"device": "tablet"}
  }'
```

### Шаг 5. Проверка идемпотентного PUT (Upsert статьи с новым ID 999)
```bash
curl -X PUT http://localhost:8080/api/v1/articles/999 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Новая статья через PUT",
    "content": "Содержимое создано через идемпотентный вызов PUT",
    "author": "Инженер",
    "publishedAt": "2026-11-14T10:00:00Z"
  }'
```
*HTTP-статус: `201 Created` при первом создании.*

Повторный вызов той же команды:
```bash
curl -X PUT http://localhost:8080/api/v1/articles/999 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Новая статья через PUT",
    "content": "Содержимое создано через идемпотентный вызов PUT",
    "author": "Инженер",
    "publishedAt": "2026-11-14T10:00:00Z"
  }'
```
*HTTP-статус: `200 OK` (ресурс обновлен, состояние сервера идентично).*

### Шаг 6. Проверка идемпотентного DELETE
```bash
curl -i -X DELETE http://localhost:8080/api/v1/articles/999
curl -i -X DELETE http://localhost:8080/api/v1/articles/999
```
*Оба вызова возвращают `204 No Content` без ошибок.*

### Шаг 7. Проверка валидации (400 Bad Request)
```bash
curl -i -X POST http://localhost:8080/api/v1/articles \
  -H "Content-Type: application/json" \
  -d '{"title":"","content":"","author":""}'
```
*Ответ: 400 Bad Request со списком незаполненных обязательных полей.*

### Шаг 8. Полная очистка БД, MongoDB и кэшей
```bash
curl -X DELETE http://localhost:8080/api/v1/data-generator/clear
```
*Ответ: все хранилища и кэши успешно очищены.*
