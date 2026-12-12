# Plugin Catalog API

ASP 2026 Fall final project, Omer Faruk Uyar, 20268501

## About

Noctalia is a Linux desktop shell that can be extended with community plugins (bar widgets, panels, launcher providers). This API serves the plugin catalog inspired by that:

- **Anyone** can list plugins, filter them by type, and read a plugin's reviews.
- **Logged-in users** review the plugins. One review per plugin, deprecated plugins cannot be reviewed. They can list, edit and delete their own reviews.
- **Admin** creates, edits and deletes plugins, and may read or delete any review, no editing though.

Built with Spring Boot, MySQL (mariadb on linux), Spring Data JPA, Spring Security and JWT.

## Setup

You need **Java JDK 21** and **MySQL** (or mariadb) running on `localhost:3306`.

1. Create the database and its user by running [setup.sql](setup.sql) as an administrator:

    ```shell
    mysql -u root -p < setup.sql
    ```

2. Create the tables and the sample data by running [reset.sql](reset.sql) as `pluginapp` (password `pluginapp1234`):

   ```shell
   mysql -u pluginapp -p plugindb < reset.sql
   ```

   This drops and recreates every table, so run it again whenever you want the starting state back. The source of truth is reset.sql

### Database

| Table           | Columns                                                                                                                                              |
| --------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| `app_user`      | `id`, `username` (unique), `password_hash` (BCrypt), `role` (`USER` or `ADMIN`)                                                                      |
| `plugin`        | `id`, `name` (unique), `author`, `description` (≤ 300), `type` (`WIDGET`, `PANEL`, `LAUNCHER`, `SERVICE`), `released_on`, `deprecated`               |
| `review`        | `id`, `plugin_id` → `plugin`, `owner_id` → `app_user`, `created_at`, `rating` (1–10), `comment` (≤ 1000, optional); unique (`plugin_id`, `owner_id`) |
| `refresh_token` | `id`, `token_hash` (SHA-256, unique), `user_id` → `app_user`, `expires_at`                                                                           |

One plugin has many reviews, each review belongs to one plugin and to one account.

### Sample data

| Accounts | Password    | Role  |
| -------- | ----------- | ----- |
| `mina`   | `mina1234`  | USER  |
| `omar`   | `omar1234`  | USER  |
| `admin`  | `admin1234` | ADMIN |

| id  | Plugin          | Type     | Reviews (owner)    | Shows                                   |
| --- | --------------- | -------- | ------------------ | --------------------------------------- |
| 1   | Bookmarks       | LAUNCHER | 1 (mina), 4 (omar) | P5 → 409; mina reviewing it again → 409 |
| 2   | Daily Wallpaper | SERVICE  | 2 (mina), 5 (omar) |                                         |
| 3   | Example         | WIDGET   | none               | P5 → 204; a successful C1               |
| 4   | Upbeat          | PANEL    | 3 (mina), 6 (omar) | deprecated: Rule A on C1 and C5         |

## Run

```shell
gradlew.bat bootRun
# './gradlew bootRun' for linux
```

The server starts on <http://localhost:8080>. Swagger UI lists every endpoint at <http://localhost:8080/swagger-ui.html>.

Then run `reset.sql` and open [api.http](api.http) (with IntelliJ HTTP Client or the VS Code REST Client) and run the requests from top to bottom, later requests use the tokens and ids from earlier ones.

### Settings

Secrets are read from environment variables. Each has a class-only default in `application.properties`, so the project starts without them.

| Variable       | Property                                     | Class-only default                            |
| -------------- | -------------------------------------------- | --------------------------------------------- |
| `DB_PASSWORD`  | `spring.datasource.password`                 | `pluginapp1234`                               |
| `JWT_SECRET`   | `app.jwt.secret` (at least 32 bytes)         | `week10-dev-only-secret-change-me-0123456789` |
| `CORS_ORIGINS` | `app.cors.allowed-origins` (comma separated) | `http://localhost:5500,http://127.0.0.1:5500` |

```shell
set JWT_SECRET=a-long-random-secret-of-at-least-32-bytes
# '$env:JWT_SECRET="a-long-random-secret-of-at-least-32-bytes"' for powershell
# 'export JWT_SECRET=a-long-random-secret-of-at-least-32-bytes' for linux
```

## API

Every request and response body is a record (DTO); no JPA entity is ever sent or accepted. Creating answers `201` with a `Location` header, deleting answers `204` with no body.

| #   | Method | Path                        | Who may call it   | Success        | Also answers                                            |
| --- | ------ | --------------------------- | ----------------- | -------------- | ------------------------------------------------------- |
| A1  | POST   | `/api/auth/signup`          | anyone            | 201            | 400, 409 (username taken)                               |
| A2  | POST   | `/api/auth/login`           | anyone            | 200 + token    | 400, 401                                                |
| P1  | POST   | `/api/plugins`              | admin             | 201 + Location | 400, 401, 403, 409 (name taken)                         |
| P2  | GET    | `/api/plugins?type=PANEL`   | anyone            | 200            | 400 (unknown type)                                      |
| P3  | GET    | `/api/plugins/{id}`         | anyone            | 200            | 404                                                     |
| P4  | PUT    | `/api/plugins/{id}`         | admin             | 200            | 400, 401, 403, 404, 409 (name taken)                    |
| P5  | DELETE | `/api/plugins/{id}`         | admin             | 204            | 401, 403, 404, 409 (has reviews)                        |
| C1  | POST   | `/api/plugins/{id}/reviews` | logged in → owner | 201 + Location | 400, 401, 404, 400 (B), 409 (A), 409 (already reviewed) |
| C2  | GET    | `/api/plugins/{id}/reviews` | anyone            | 200            | 404                                                     |
| C3  | GET    | `/api/reviews/mine`         | logged in — own   | 200            | 401                                                     |
| C4  | GET    | `/api/reviews/{id}`         | owner or admin    | 200            | 401, 403, 404                                           |
| C5  | PUT    | `/api/reviews/{id}`         | owner only        | 200            | 400, 401, 403, 404, 400 (B), 409 (A)                    |
| C6  | DELETE | `/api/reviews/{id}`         | owner or admin    | 204            | 401, 403, 404                                           |

### Bodies

```http
POST /api/plugins
{"name": "Clock", "author": "someone", "description": "A bar clock.", "type": "WIDGET", "releasedOn": "2026-11-01", "deprecated": false}

POST /api/plugins/3/reviews
{"rating": 8, "comment": "Small and useful."}
```

## Rules

| Rule | What it checks                                                                      | Endpoints  | Status | Message                                                        | Checked in       |
| ---- | ----------------------------------------------------------------------------------- | ---------- | ------ | -------------------------------------------------------------- | ---------------- |
| A    | A review cannot be created or edited for a deprecated plugin.                       | C1, C5     | 409    | `plugin 4 is deprecated and no longer accepts reviews`         | `ReviewService`  |
| B    | A rating of 1 or 2 must come with a comment of at least 20 characters.              | C1, C5     | 400    | `a rating of 1 or 2 needs a comment of at least 20 characters` | `ReviewService`  |
| C    | Only the owner may edit a review; only the owner or an admin may read or delete it. | C4, C5, C6 | 403    | `review 4 belongs to another user`                             | `ReviewService`  |
| D    | Only an admin may create, edit or delete plugins.                                   | P1, P4, P5 | 403    | `admin role required`                                          | `SecurityConfig` |

Other conflicts:

- One review per user per plugin (C1): 409 `you have already reviewed plugin 1`. Checked in `ReviewService` first; the unique key (`plugin_id`, `owner_id`) is the safety net behind it.
- Plugin names are unique (P1, P4): 409 when the name is taken.
- A plugin that still has reviews cannot be deleted (P5): 409. Checked in `PluginService`; the foreign key is the safety net behind it.

### Order of the refusals on C1

1. **401** — no or bad login (the security filters, before any controller runs)
2. **400** — the body fails Bean Validation (`@Valid`): rating not 1–10, comment too long
3. **404** — no such plugin
4. **400** — Rule B
5. **409** — Rule A
6. **409** — already reviewed

C5 follows the same idea: 401 → 400 (`@Valid`) → 404 → 403 (Rule C) → 400 (Rule B) → 409 (Rule A). A review has to be loaded (404) before we can ask whose it is (403).

## Authentication

Passwords are stored only as BCrypt hashes. No response contains a password or a hash: accounts are answered as `UserResponse` (`id`, `username`, `role`). Sign-up always creates a `USER`; the admin comes from `reset.sql` only.

Log in:

```http
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{"username": "mina", "password": "mina1234"}
```

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 1800,
  "refreshToken": "JQM6NI-Txg7JIivZhn0X8..."
}
```

Then send the access token on every request that needs a login:

```http
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

The access token is a JWT signed with HS256 (secret from `JWT_SECRET`) and lives 30 minutes. Its payload has `iss` (`plugin-api`), `sub` (the username), `role`, `iat` and `exp`. The `role` claim becomes `ROLE_USER` or `ROLE_ADMIN`.

The refresh token lives 7 days; only its SHA-256 is stored. `POST /api/auth/refresh` with `{"refreshToken": "..."}` exchanges it for a new pair, `POST /api/auth/logout` deletes it.

### Who may call what

| Endpoint   | Nobody | USER               | ADMIN              |
| ---------- | ------ | ------------------ | ------------------ |
| P2, P3, C2 | yes    | yes                | yes                |
| P1, P4, P5 | 401    | 403 (Rule D)       | yes                |
| C1         | 401    | yes, as the owner  | yes, as the owner  |
| C3         | 401    | own reviews        | own reviews        |
| C4, C6     | 401    | own only, else 403 | any                |
| C5         | 401    | own only, else 403 | own only, else 403 |

### CORS

Browser pages on the origins in `CORS_ORIGINS` (default `http://localhost:5500`) may call `/api/**` with `GET`, `POST`, `PUT`, `DELETE` and the `Authorization` and `Content-Type` headers; `Location` is exposed.

## Errors

Every error response has the same JSON body, `ApiError`, built in one place: `ApiExceptionHandler` (`@RestControllerAdvice`). Services throw exceptions; the handler turns each one into a status and an `ApiError`. Controllers have no try/catch.

```json
{
  "timestamp": "2026-12-08T10:15:30.123Z",
  "status": 409,
  "error": "Conflict",
  "message": "plugin 4 is deprecated and no longer accepts reviews",
  "path": "/api/plugins/4/reviews"
}
```

| Status | Meaning                                                      | Caused by                                                                                           |
| ------ | ------------------------------------------------------------ | --------------------------------------------------------------------------------------------------- |
| 400    | The request is wrong; fix it and send it again.              | Bean Validation (`@Valid`), Rule B, unreadable JSON, a bad value in the URL (`?type=THEME`, `/abc`) |
| 401    | We do not know who is calling.                               | No login, wrong username or password, an invalid or expired token                                   |
| 403    | We know who is calling, and the answer is no.                | Rule D (`SecurityConfig`), Rule C (`ReviewService`)                                                 |
| 404    | The plugin, review or URL does not exist.                    | `NotFoundException` from a service, or an unknown path                                              |
| 409    | Valid, but it clashes with existing data.                    | Rule A, duplicate review, name taken, plugin with reviews; the database refusing a write            |
| 500    | A bug on our side. The message is always `Unexpected error`. | Anything else — no request in `api.http` should cause it                                            |

## Tests

MySQL must be running with clean `reset.sql` data. Then:

```shell
gradlew.bat test
# './gradlew test' for linux
```

| Class               | Kind                                    | Covers |
| ------------------- | --------------------------------------- | ------ |
| `ReviewServiceTest` | JUnit + Mockito, no Spring, no database | TODO   |
| `ApiFailureTest`    | `@SpringBootTest` + MockMvc, MySQL      | TODO   |

Required failures: Rule A → 409, Rule B → 400, Rule C → 403, Rule D → 403, no token → 401, P5 with reviews → 409, validation fails → 400.

## Client

A single HTML page with JavaScript in [`client/`](client/): a small plugin store with a login box, plugin cards and reviews. Serve it on port 5500 (the origin allowed by CORS):

```shell
cd client
python -m http.server 5500
```

Then open <http://localhost:5500>. It does the five things of R10:

1. Log in and keep the token.
2. Show the list of plugins (P2).
3. Create a review (C1).
4. Show the logged-in user's reviews (C3).
5. When the server refuses (400, 401, 403, 409), show the `message` from the `ApiError`.

## AI use

I used AI to copy my `hello-server` project into this folder as a template, rename it for the plugin domain and help me format this readme according to final proposal since it is the design document and source of truth.
