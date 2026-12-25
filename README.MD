# Task Manager

**Task Manager** — REST API для управления персональными задачами с поддержкой пользователей, ролей, JWT-аутентификации и обновления токенов. Приложение позволяет создавать задачи, управлять их статусами, устанавливать приоритеты и сроки выполнения.

Проект построен на **Java Spring Boot** с использованием монолитной архитектуры.

## Содержание

- [Возможности](#возможности)
- [Технологический стек](#технологический-стек)
- [Архитектура](#архитектура)
- [Быстрый запуск](#быстрый-запуск)
- [Конфигурация](#конфигурация)
- [API Endpoints](#api-endpoints)
- [Статусы и приоритеты задач](#статусы-и-приоритеты-задач)
- [Мониторинг](#мониторинг)
- [Тестирование](#тестирование)
- [Автор](#автор)

## Возможности

### Управление пользователями
- Регистрация пользователей.
- Хранение паролей в виде BCrypt-хешей.
- Смена пароля авторизованным пользователем.
- Автоматическое назначение роли `USER` при регистрации.

### Аутентификация и безопасность
- JWT-аутентификация.
- Access Token с временем жизни 15 минут.
- Refresh Token с временем жизни 7 дней.
- Ротация Refresh Token.
- Хранение SHA-256-хеша Refresh Token вместо исходного значения.
- Отзыв токенов при выходе из системы.
- Отзыв активных Refresh Token при смене пароля.
- Ролевая модель `USER` и `ADMIN`.

### Управление задачами
- Создание, просмотр, редактирование и удаление задач.
- Изменение статуса задачи с проверкой допустимых переходов.
- Установка приоритета и дедлайна.
- Фильтрация задач по статусу, приоритету, владельцу и сроку выполнения.
- Пагинация результатов.
- Получение количества завершённых задач.
- Разделение доступа к задачам по владельцам.

### Администрирование
- Просмотр всех задач пользователей для администратора.
- Получение задач выбранного пользователя.
- Управление задачами других пользователей.
- Назначение владельца при создании задачи.

### Инфраструктура
- Docker и Docker Compose.
- PostgreSQL в отдельном контейнере.
- Liquibase для управления миграциями БД.
- Логирование HTTP-запросов.
- Spring Boot Actuator и Micrometer.
- Пользовательские метрики приложения.

## Технологический стек

| Категория | Технологии |
|---|---|
| Язык | Java 26 |
| Фреймворк | Spring Boot 4.2.1 |
| Web | Spring Web MVC |
| Безопасность | Spring Security |
| Аутентификация | JWT, JJWT |
| Работа с БД | Spring Data JPA, Hibernate |
| База данных | PostgreSQL 17 |
| Миграции | Liquibase |
| Валидация | Jakarta Bean Validation |
| Хеширование паролей | BCrypt |
| Мониторинг | Spring Boot Actuator, Micrometer |
| Логирование | SLF4J, Logback |
| Тестирование | JUnit, Mockito, Spring Test |
| Сборка | Maven |
| Контейнеризация | Docker, Docker Compose |
| Контроль версий | Git |

## Архитектура

Проект использует подход **Modular Monolith** с разделением функциональности на модули.

Основная структура:

```text
src/main/java/ru/javarush/app/
├── user/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   ├── dto/
│   └── mapper/
│
├── task/
│   ├── controller/
│   ├── service/
│   ├── repository/
│   ├── entity/
│   ├── dto/
│   ├── mapper/
│   └── exception/
│
├── security/
│   ├── config/
│   ├── controller/
│   ├── dto/
│   ├── jwt/
│   ├── service/
│   ├── handler/
│   └── refresh/
│
├── exception/
├── logging/
└── TaskManagerApplication.java
```

Основные модули:

- **User Module** — регистрация пользователей и управление учётными данными.
- **Task Module** — бизнес-логика управления задачами.
- **Security Module** — JWT-аутентификация, авторизация и Refresh Token.
- **Logging Module** — логирование HTTP-запросов.

## Быстрый запуск

### Требования

Для запуска необходимы:

- Docker Desktop;
- Docker Compose;
- Git.

Java и Maven на локальной машине для запуска через Docker не требуются: сборка приложения выполняется внутри Docker.

### 1. Создание `.env`

В корне проекта создай файл `.env`:

```dotenv
DB_USERNAME=postgres_username
DB_PASSWORD=change_this_password
JWT_SECRET=your_base64_secret
```

### 2. Запуск приложения

```bash
docker compose up --build -d
```

Команда:
- собирает Docker-образ приложения;
- запускает PostgreSQL;
- ожидает готовности базы данных;
- запускает Spring Boot;
- выполняет Liquibase-миграции.

### 4. Проверка состояния

```bash
docker compose ps
```

Проверка Health endpoint:

```bash
curl http://localhost:8080/actuator/health
```

Ожидаемый результат:

```json
{
  "groups": ["liveness", "readiness"],
  "status": "UP"
}
```

## API Endpoints

Базовый адрес:

```text
http://localhost:8080
```

### User API

| Метод | Endpoint | Описание | Доступ |
|---|---|---|---|
| POST | `/api/v1/users/register` | Регистрация пользователя | Public |
| POST | `/api/v1/users/me/password` | Смена пароля | Authenticated |

### Authentication API

| Метод | Endpoint | Описание | Доступ |
|---|---|---|---|
| POST | `/api/v1/auth/login` | Вход в систему | Public |
| POST | `/api/v1/auth/refresh` | Обновление токенов | Public |
| POST | `/api/v1/auth/logout` | Выход из системы | Public |

### Task API

| Метод | Endpoint | Описание | Доступ |
|---|---|---|---|
| POST | `/api/v1/tasks` | Создание задачи | Authenticated |
| GET | `/api/v1/tasks` | Поиск и получение задач с фильтрацией | Authenticated |
| GET | `/api/v1/tasks/{id}` | Получение задачи по ID | Authenticated |
| PUT | `/api/v1/tasks/{id}` | Обновление задачи | Authenticated |
| DELETE | `/api/v1/tasks/{id}` | Удаление задачи | Authenticated |
| PATCH | `/api/v1/tasks/{id}/status` | Изменение статуса задачи | Authenticated |
| GET | `/api/v1/tasks/users/{userId}` | Получение задач выбранного пользователя | ADMIN |

Примечание: доступ к задачам ограничен ролью пользователя. `USER` работает только со своими задачами, `ADMIN` может просматривать и изменять задачи других пользователей.

### Фильтрация задач

Для получения задач поддерживаются параметры фильтрации:

- `status` — статус задачи;
- `priority` — приоритет;
- `ownerId` — идентификатор владельца (для ADMIN);
- `deadlineBefore` — задачи со сроком раньше указанной даты;
- параметры пагинации Spring Data: `page`, `size`, `sort`.

Пример:

```http
GET /api/v1/tasks?status=IN_PROGRESS&page=0&size=10
```

### Пример регистрации

```http
POST /api/v1/users/register
Content-Type: application/json
```

```json
{
  "email": "user@example.com",
  "password": "StrongPassword123"
}
```

### Пример входа

```http
POST /api/v1/auth/login
Content-Type: application/json
```

```json
{
  "email": "user@example.com",
  "password": "StrongPassword123"
}
```

В ответ приложение возвращает:

- `accessToken`;
- `refreshToken`;
- `tokenType`;
- `expiresIn`.

Для защищённых endpoints необходимо передавать Access Token:

```http
Authorization: Bearer <ACCESS_TOKEN>
```

### Пример создания задачи

```http
POST /api/v1/tasks
Authorization: Bearer <ACCESS_TOKEN>
Content-Type: application/json
```

```json
{
  "title": "Learn Spring Security",
  "description": "Study JWT authentication",
  "priority": "HIGH",
  "deadline": "2027-01-15T18:00:00"
}
```

## Статусы и приоритеты задач

### Статусы

| Статус | Описание |
|---|---|
| `TODO` | Ожидает выполнения |
| `IN_PROGRESS` | В процессе выполнения |
| `COMPLETED` | Выполнена |
| `CANCELLED` | Отменена |

`COMPLETED` и `CANCELLED` являются конечными статусами.

### Приоритеты

| Приоритет | Описание |
|---|---|
| `LOW` | Низкий |
| `MEDIUM` | Средний |
| `HIGH` | Высокий |

По умолчанию новой задаче назначается приоритет `LOW`.

## Мониторинг

Приложение использует Spring Boot Actuator и Micrometer.

Доступные endpoints:

| Endpoint | Описание |
|---|---|
| `/actuator/health` | Общее состояние приложения |
| `/actuator/health/liveness` | Проверка жизнеспособности |
| `/actuator/health/readiness` | Проверка готовности |
| `/actuator/info` | Информация о приложении |
| `/actuator/metrics` | Список метрик |

Дополнительные пользовательские метрики:

- `tasks.created` — количество созданных задач;
- `tasks.completed` — количество завершённых задач.

`/actuator/health` доступен без авторизации. Остальные endpoints требуют аутентификации.

## Логирование

Для логирования используется SLF4J и Logback.

Реализовано:
- логирование HTTP-метода и URI;
- фиксация HTTP-статуса;
- измерение времени обработки запроса;
- логирование IP-адреса клиента;
- запись логов в консоль и файл;
- ротация файлов логов.

Пароли, JWT и Refresh Token не должны попадать в логи.

## Тестирование

Для тестирования используются:

- JUnit;
- Mockito;
- Spring Test.

Основной акцент сделан на unit-тестировании бизнес-логики, сервисов, контроллеров и компонентов безопасности.

repository-тесты требуют доступной PostgreSQL.

## Автор

**Семенихин Илья — Java University 61**


---

*Task Manager — pet project, созданный для практического изучения Java, Spring Boot, REST API, Spring Security, JWT, PostgreSQL, Docker и CI/CD.*