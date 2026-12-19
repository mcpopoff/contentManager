# Система управления контентом для мультиформатного медиапортала

---

## Описание проекта

Приложение представляет собой REST API для управления контентом:
1. Статьи
2. Видео
3. Подкасты
4. Эпизоды подкастов
5. Комментарии
6. Статистика просмотров

Дополнительно реализован контроллер для генерации тестовых данных, доступный только на тестовом окружении(spring-профиль = staging).

---

## Технологический стек

- Java 21 + Spring Boot
- PostgreSQL 16
- MongoDB 7.0
- Redis 7
- Docker & Docker Compose
- Apache Maven

---

## Требования к окружению

- Docker 24+
- Docker Compose 2.20+
- RAM: 1Gb (2Gb+ под нагрузкой)
- CPU: 1 core (2 core под нагрузкой)
- Drive: 3Gb+ под образы и компоненты (~2.1 ГБ сами образы, без учета хранимых данных)

---

## Конфигурация

Настройки приложения вынесены в `application.yaml`, параметры передаются через переменные окружения.

Для сборки в docker переменные указаны в compose.yaml

---

## Запуск приложения

```
docker compose up --build -d
```

---

## Остановка приложения

```
docker compose down -v
```

---

## API документация

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI: http://localhost:8080/v3/api-docs

---

## Валидация данных
Валидация входных данных происходит на уровне Request DTO с использованием Jakarta Validation

---

## Обработка ошибок
Используется стандартная обработка ошибок Spring Boot с HTTP-статусами (`400 Bad Request`, `404 Not Found`, `500 Internal Server Error`).

---

## Автоматические тесты

Для запуска интеграционных тестов должен быть запущен Docker (Spring Boot автоматически поднимает сервисы из `compose.yaml`).

Запуск всех тестов:
```
# Windows
.\mvnw.cmd test

# Linux / macOS
./mvnw test
```

Только модульные тесты (без Docker):
```
# Windows
.\mvnw.cmd test "-Dtest=*ServiceTest"

# Linux / macOS
./mvnw test -Dtest=*ServiceTest
```

---

## Демонстрационные сценарии

Все запросы для тестирования и демонстрации собраны в Postman-коллекцию (`baseUrl = http://localhost:8080`):
`postman/contentManager_popov_is.postman_collection.json`

Базовый сценарий проверки:
1. Наполнить БД тестовыми данными: `POST /api/v1/data-generator`
2. Получить/создать/изменить/удалить контент (`/api/v1/articles`, `/api/v1/videos`, `/api/v1/podcasts`, `/api/v1/episodes`)
3. Добавить комментарий и ответ к нему, получить дерево комментариев (`/api/v1/comments`)
4. Проверить просмотры и топ-10 материалов (`/api/v1/stats`)
5. Очистить БД и Redis: `DELETE /api/v1/data-generator`
