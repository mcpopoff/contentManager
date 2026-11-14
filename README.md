# Система управления контентом для мультиформатного медиапортала (Content Manager)

Итоговый проект по разработке бэкенд-приложения на **Java 21** и **Spring Boot** с использованием **PostgreSQL**, **Flyway**, **Docker Compose** и **Swagger/OpenAPI**.

---

## 📌 Описание проекта

Приложение представляет собой RESTful API для медиапортала, поддерживающее управление тремя типами контента:
1. **Статьи (Articles)**: заголовок, текст, автор, дата публикации.
2. **Видео (Videos)**: заголовок, URL видеофайла, длительность в секундах.
3. **Подкасты и их эпизоды (Podcasts & Episodes)**:
   - **Подкаст**: заголовок, список эпизодов.
   - **Эпизод подкаста**: номер выпуска, заголовок, URL аудиозаписи, длительность в секундах, внешний ключ на подкаст (`podcast_id`) с каскадным удалением.

---

## 🛠 Технологический стек

- **Язык**: Java 21
- **Фреймворк**: Spring Boot (Spring Web, Spring Data JPA, Spring Validation)
- **СУБД**: PostgreSQL
- **Миграции**: Flyway
- **Документация**: Springdoc OpenAPI / Swagger UI (OpenAPI 3.0)
- **Контейнеризация**: Docker & Docker Compose
- **Тестирование**: JUnit 5, Mockito, MockMvc, AssertJ (45 тестов: модульные и интеграционные)
- **Сборщик**: Apache Maven (Maven Wrapper)

---

## 📋 Требования к окружению

- **Установленный Docker** (версия 24+) и **Docker Compose** (версия 2.20+)
- *(Опционально для локального запуска без Docker)*: **JDK 21**

---

## 🚀 Запуск приложения

### Способ 1: Запуск в Docker Compose (рекомендуемый для проверки)

Приложение и база данных PostgreSQL запускаются одной командой:

```bash
docker compose up --build
```

После старта контейнеров:
- **Базовый адрес API**: `http://localhost:8080`
- **Документация Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI спецификация (JSON)**: `http://localhost:8080/v3/api-docs`

### Способ 2: Локальный запуск через Maven Wrapper

Если у вас установлен JDK 21:
```powershell
# Windows
.\mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

---

## 🛑 Остановка приложения

Для остановки контейнеров и освобождения ресурсов:

```bash
docker compose down -v
```

---

## 🧪 Запуск автоматических тестов

В проекте реализовано **45 тестов**, покрывающих:
- Модульные тесты сервисного слоя (`ArticleServiceTest`, `VideoServiceTest`, `PodcastServiceTest`, `EpisodeServiceTest`);
- Интеграционные тесты API с валидацией, обработкой 404/400 и проверкой каскадного удаления (`ArticleControllerIntegrationTest`, `VideoControllerIntegrationTest`, `PodcastAndEpisodeIntegrationTest`).

Команда запуска тестов:
```powershell
.\mvnw.cmd test
```

---

## 📬 Postman-коллекция

В репозитории подготовлена полная коллекция запросов для всех эндпоинтов:
📁 [`postman/content_manager_api.postman_collection.json`](file:///f:/urfu/1/java/contentManager/postman/content_manager_api.postman_collection.json)

Для использования:
1. Откройте Postman.
2. Нажмите **Import** и выберите файл коллекции.
3. Коллекция уже содержит предустановленные переменные `baseUrl`, тела запросов и сценарии успешных и негативных кейсов.

---

## 🎬 Демонстрационный сценарий (cURL)

Ниже представлен пошаговый сценарий для проверки всех функций API.

### 1. Работа со статьями

#### 1.1 Создание статьи (POST /api/v1/articles)
```bash
curl -X POST http://localhost:8080/api/v1/articles \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Введение в архитектуру Spring Boot",
    "content": "Полное руководство по разработке масштабируемых систем.",
    "author": "Иван Петров",
    "publishedAt": "2026-11-14T10:00:00Z"
  }'
```
*Ожидаемый ответ*: HTTP 201 Created с JSON созданной статьи (поле `id: 1`).

#### 1.2 Получение всех статей (GET /api/v1/articles)
```bash
curl -X GET http://localhost:8080/api/v1/articles
```

#### 1.3 Обновление статьи (PUT /api/v1/articles/1)
```bash
curl -X PUT http://localhost:8080/api/v1/articles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Введение в архитектуру Spring Boot (Обновлено)",
    "content": "Дополненный материал с примерами интеграционных тестов.",
    "author": "Иван Петров",
    "publishedAt": "2026-11-14T12:00:00Z"
  }'
```

---

### 2. Работа с видео

#### 2.1 Создание видео (POST /api/v1/videos)
```bash
curl -X POST http://localhost:8080/api/v1/videos \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Практика Docker Compose для Java-разработчиков",
    "url": "https://media.example.com/videos/docker-compose-guide.mp4",
    "durationSeconds": 3600
  }'
```
*Ожидаемый ответ*: HTTP 201 Created с `id: 1`.

#### 2.2 Получение видео по ID (GET /api/v1/videos/1)
```bash
curl -X GET http://localhost:8080/api/v1/videos/1
```

---

### 3. Работа с подкастами и эпизодами

#### 3.1 Создание подкаста (POST /api/v1/podcasts)
```bash
curl -X POST http://localhost:8080/api/v1/podcasts \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Архитектурные беседы"
  }'
```
*Ожидаемый ответ*: HTTP 201 Created с `id: 1`.

#### 3.2 Добавление эпизода к созданному подкасту (POST /api/v1/podcasts/1/episodes)
```bash
curl -X POST http://localhost:8080/api/v1/podcasts/1/episodes \
  -H "Content-Type: application/json" \
  -d '{
    "episodeNumber": 1,
    "title": "Выпуск 1. Монолиты против микросервисов",
    "audioUrl": "https://media.example.com/audio/ep1.mp3",
    "durationSeconds": 2400
  }'
```
*Ожидаемый ответ*: HTTP 201 Created, `podcastId: 1`.

#### 3.3 Получение подкаста со списком его эпизодов (GET /api/v1/podcasts/1)
```bash
curl -X GET http://localhost:8080/api/v1/podcasts/1
```
*Ожидаемый ответ*: Объект подкаста, содержащий массив `episodes` с только что созданным эпизодом.

#### 3.4 Проверка каскадного удаления (DELETE /api/v1/podcasts/1)
Удаление подкаста автоматически удаляет все его связанные эпизоды:
```bash
# Удаляем подкаст
curl -X DELETE http://localhost:8080/api/v1/podcasts/1

# Проверяем, что эпизод удалился каскадно (возвращает 404 Not Found)
curl -X GET http://localhost:8080/api/v1/episodes/1
```

---

### 4. Тестирование обработки ошибок

#### 4.1 Валидация входных данных (POST с невалидным телом)
```bash
curl -X POST http://localhost:8080/api/v1/articles \
  -H "Content-Type: application/json" \
  -d '{
    "title": "",
    "content": "",
    "author": ""
  }'
```
*Ожидаемый ответ*: **HTTP 400 Bad Request** с описанием полей, не прошедших валидацию:
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Ошибка валидации данных",
  "path": "/api/v1/articles",
  "details": [
    "Заголовок статьи обязателен",
    "Текст статьи обязателен",
    "Автор обязателен",
    "Дата публикации обязательна"
  ]
}
```

#### 4.2 Обращение к несуществующему ресурсу
```bash
curl -X GET http://localhost:8080/api/v1/articles/99999
```
*Ожидаемый ответ*: **HTTP 404 Not Found** с сообщением:
```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Статья с id 99999 не найдена",
  "path": "/api/v1/articles/99999"
}
```
