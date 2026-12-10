# Часть 1. README.md

```markdown
# Docs — блог-платформа на Spring Boot 4

Пет-проект: блог с серверным рендерингом, ролевой моделью доступа и санитизацией пользовательского HTML. Демонстрирует работу со Spring Security, JPA и Thymeleaf в одном приложении.

## Возможности

- Публичный список опубликованных статей (`/articles`) с пагинацией
- Просмотр статьи по id (`/articles/{id}`)
- Регистрация и вход (form-login, BCrypt)
- Создание и редактирование статей с WYSIWYG-редактором (Quill 2)
- Санитизация HTML статей через **OWASP Java HTML Sanitizer** (whitelist тегов)
- Три роли: **OBSERVER** (чтение), **AUTHOR** (свои статьи), **ADMIN** (всё + управление ролями)
- Админка `/admin/users` — повышение/понижение ролей
- Кастомные страницы 403 / 404
- Автозапуск PostgreSQL через `spring-boot-docker-compose`

## Роли и права

| Действие | Гость | OBSERVER | AUTHOR | ADMIN |
|---|:---:|:---:|:---:|:---:|
| Читать опубликованные статьи | ✅ | ✅ | ✅ | ✅ |
| Читать свой черновик | ❌ | ❌ | ✅ | ✅ |
| Создавать статью | ❌ | ❌ | ✅ | ✅ |
| Редактировать свою статью | ❌ | ❌ | ✅ | ✅ |
| Редактировать чужую статью | ❌ | ❌ | ❌ | ✅ |
| Управлять ролями (`/admin/**`) | ❌ | ❌ | ❌ | ✅ |

Новые пользователи регистрируются с ролью `OBSERVER`.

## Стек

- **Java 25**, Spring Boot **4.2.0**
- Spring MVC + Thymeleaf (+ `thymeleaf-extras-springsecurity6`)
- Spring Data JPA / Hibernate 7
- Spring Security 7 (form-login, BCrypt, method security)
- OWASP Java HTML Sanitizer
- Quill 2 (WYSIWYG, CDN)
- PostgreSQL 16 (Docker Compose)
- Maven, Lombok
- JUnit 5, Mockito, `spring-security-test`

## Быстрый старт

Требуется Docker (для БД) и JDK 25.

```bash
docker compose up -d
./mvnw spring-boot:run
```

Открыть <http://localhost:8080>.

При первом запуске `DataInitializer` создаёт администратора:

- логин: **`admin`**
- пароль: **`admin123`**

Если старая база осталась от предыдущей версии схемы — пересоздайте volume:

```bash
docker compose down -v
docker compose up -d
```

## Тесты

```bash
./mvnw test
```

- `HtmlSanitizerUtilTest` — юнит, проверяет политику OWASP
- `UserServiceTest` — юнит, Mockito
- `ArticleServiceTest` — юнит, Mockito (права, создание, редактирование)
- `ArticleControllerSecurityTest` — `@WebMvcTest`, проверка 200/302, роли, CSRF

Все тесты, кроме `DocsApplicationTests`, не требуют запущенной БД.

`DocsApplicationTests` — smoke-тест загрузки контекста, требует Docker.

## Структура проекта

```
src/main/java/com/vasyan/documentation/docs/
├── DocsApplication.java
├── config/
│   ├── SecurityConfig.java       — цепочка фильтров, правила URL, BCrypt
│   ├── SanitizerConfig.java      — PolicyFactory OWASP
│   └── DataInitializer.java      — seed admin + первая статья
├── security/
│   ├── CustomUserDetailsService.java
│   └── UserPrincipal.java        — адаптер User → UserDetails
├── user/
│   ├── User.java, Role.java
│   ├── UserRepository.java
│   └── UserService.java
├── article/
│   ├── Article.java
│   ├── ArticleRepository.java
│   ├── ArticleService.java       — бизнес-логика, права, санитизация
│   ├── ArticleController.java
│   └── dto/ArticleForm.java
├── admin/
│   └── AdminController.java      — управление ролями
├── web/
│   ├── HomeController.java
│   └── AuthController.java
└── common/
    ├── exception/
    │   ├── ArticleNotFoundException.java
    │   └── GlobalExceptionHandler.java
    └── util/
        └── HtmlSanitizerUtil.java
```

## Безопасность

- **XSS.** HTML статей очищается `PolicyFactory` (FORMATTING + LINKS + BLOCKS + IMAGES) на входе, до сохранения в БД. В шаблоне используется `th:utext`, но это безопасно: в БД уже лежит очищенный HTML. Заголовок выводится через `th:text` (экранируется).
- **IDOR.** Проверка владения — в `ArticleService.canEdit`, не только на уровне URL. `GET /articles/{id}/edit` пропускает любую аутентифицированную роль с `AUTHOR`/`ADMIN`, но сервис сверяет `author.username` с текущим.
- **CSRF.** Включён по умолчанию. Thymeleaf автоматически добавляет `_csrf` в `<form th:action>`.
- **Пароли.** BCrypt через `PasswordEncoder` — используется и в регистрации, и в `CustomUserDetailsService`.
- **Секреты.** `spring.datasource.*` не хранятся в конфиге — параметры подставляет `spring-boot-docker-compose` из `compose.yaml`. JWT-секрет читается из `${JWT_SECRET:...}`.

## Что осознанно не реализовано

- **JWT-аутентификация.** Для браузерного сценария с Thymeleaf достаточно сессий. В `security/` оставлены заглушки под будущий REST API; зависимости `jjwt-*` в `pom.xml` уже есть.
- **Flyway / Liquibase.** Для MVP используется `ddl-auto=update`. В продакшене заменил бы на миграции, `ddl-auto=validate`.
- **Пагинация в UI.** Контроллер принимает `?page=N`, но кнопок в шаблоне пока нет.
- **Optimistic locking.** `@Version` не добавлен — при одновременном редактировании последний сохранивший перетрёт первого.
- **Rate limiting** на `/login` и `/register`.
- **Email-подтверждение** регистрации.
- **REST API** — только MVC-контроллеры.

## Известные ограничения

- Hibernate 7 создаёт `CHECK (role IN (...))` на колонке `role`. При добавлении новых ролей нужна миграция схемы или пересоздание volume.
- WYSIWYG грузится с CDN (jsdelivr). Для оффлайн-разработки нужно заменить на локальные файлы.

## Лицензия

MIT