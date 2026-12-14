# Content Community Engine

## Project Overview

Content Community Engine is an educational Java backend for a small publishing community. It combines a public feed with draft management, likes, threaded comments, and a separate user task module. The project demonstrates how a Spring Boot application uses PostgreSQL constraints, service transactions, and different pagination strategies to support a REST API.

**Project status:** This is a portfolio project for local development and testing. It lacks a complete authentication and authorization model and is not ready for production use.

## Features

- User profiles with unique usernames and email addresses.
- User-scoped tasks with status, priority, due dates, and filtering.
- Draft and published posts with server-generated slugs, tags, and a searchable public feed.
- Like toggling on published posts with a stored count.
- Top-level comments and one level of replies, with editing and deletion scoped to the author ID.
- A `seed` profile and a Bruno collection for repeatable API testing.

## Tech Stack

| Area | Technologies |
| --- | --- |
| Language and build | Java 21, Maven Wrapper |
| Application | Spring Boot 4.1.2, Spring MVC, Jakarta Bean Validation |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL 16, Flyway |
| Mapping and tooling | MapStruct, Lombok, Docker Compose, Bruno |

## Architecture

Spring MVC controllers validate request DTOs and delegate to services. Services own transaction boundaries and business rules, then use Spring Data JPA repositories for persistence. MapStruct converts entities into DTOs within the service transaction. Open Session in View is disabled. A centralized exception handler returns Spring `ProblemDetail` responses for cases such as validation errors, missing resources, conflicts, and ownership violations.

## Database Design

| Tables | Purpose |
| --- | --- |
| `users`, `tasks` | Users have UUIDs and unique usernames and emails. Each task belongs to a user. |
| `posts` | Each post has an author, a unique slug, a publication state, and a stored like count. |
| `tags`, `post_tags` | A join table associates posts with reusable, uniquely named tags. |
| `post_likes` | A composite primary key on `(post_id, user_id)` permits one like per user per post. |
| `comments` | Each comment belongs to a post and an author. An optional self-reference links a reply to its parent. |

Foreign keys enforce relationships. Deletions cascade to dependent rows, including replies when a parent comment is deleted. The service limits replies to one level and checks that parent and reply refer to the same post.

## API Endpoints

All paths are relative to `/api/v1`.

| Domain | Method | Path | Operation |
| --- | --- | --- | --- |
| Users | POST | `/users` | Create a user |
| Users | GET | `/users/{id}` | Find a user by ID |
| Users | GET | `/users/by-username/{username}` | Find a user by username |
| Users | PUT | `/users/{id}` | Update a user |
| Users | DELETE | `/users/{id}` | Delete a user |
| Tasks | POST | `/users/{userId}/tasks` | Create a task |
| Tasks | GET | `/users/{userId}/tasks` | List and filter tasks |
| Tasks | GET | `/users/{userId}/tasks/{taskId}` | Get a task |
| Tasks | PUT | `/users/{userId}/tasks/{taskId}` | Update a task |
| Tasks | PATCH | `/users/{userId}/tasks/{taskId}/status` | Change the status via the `status` query parameter |
| Tasks | DELETE | `/users/{userId}/tasks/{taskId}` | Delete a task |
| Posts | GET | `/posts` | Browse the published feed |
| Posts | GET | `/posts/{slug}` | Get a published post by slug |
| Posts | GET | `/users/{userId}/posts` | List a user's drafts and published posts |
| Posts | POST | `/users/{userId}/posts` | Create a post |
| Posts | PUT | `/users/{userId}/posts/{postId}` | Edit a post or change its publication state |
| Posts | POST | `/users/{userId}/posts/{postId}/likes/toggle` | Toggle a like and return `liked` |
| Posts | DELETE | `/users/{userId}/posts/{postId}` | Delete a post |
| Comments | GET | `/posts/{postId}/comments` | List top-level comments |
| Comments | GET | `/comments/{commentId}/replies` | List replies |
| Comments | POST | `/users/{userId}/posts/{postId}/comments` | Create a comment or reply |
| Comments | PUT | `/users/{userId}/comments/{commentId}` | Edit comment content |
| Comments | DELETE | `/users/{userId}/comments/{commentId}` | Delete a comment |

## Pagination and Filtering

| Listing | Strategy | Ordering and filters |
| --- | --- | --- |
| Published feed | Composite cursor | Newest first by `(publishedAt, id)`. Case-insensitive substring search over titles and bodies via `keyword`, plus exact tag-name matching via `tag`. |
| Top-level comments | Composite cursor | Newest first by `(createdAt, id)`. |
| Replies | Composite cursor | Oldest first by `(createdAt, id)`. |
| User posts | Offset | Zero-based `page` and `size`, optional `status`, ordered by `updatedAt DESC, id DESC`. |
| User tasks | Offset | Zero-based `page` and `size`, optional `sort`, and `status` and `dueBefore` filters. |

Cursor routes default to `size=10` and accept sizes from 1 to 100. Start without a cursor. When `hasNext` is true, send the returned `nextCursor` as the URL-encoded `cursor` value with the same filters. Including the ID breaks ties when multiple rows share a timestamp. Spring Data Specifications compose filters for tasks and the public feed.

## Performance Optimizations

- Cursor queries fetch one extra row to detect the next page without a total-count query. The public feed maps only the rows returned to the client.
- Hibernate batch fetching is configured at 32 to reduce secondary queries when loading lazy associations. Entity graphs fetch authors for comment and reply lists, and fetch the author and tags for post details.
- PostgreSQL indexes support task filtering, published-feed ordering, and comment and reply lookups. Like counts are stored on posts, so feed reads do not aggregate likes per row.

## Transaction Management

Services default to read-only transactions and explicitly mark writes as transactional. A post write and its tag changes run in the same transaction, as do a like change and its counter update. Updates to managed entities use Hibernate dirty checking. Post and comment write paths flush before mapping responses so generated IDs and timestamps are available. Posts use Hibernate's `@DynamicUpdate` to limit entity updates to changed columns.

## Database Migrations

Flyway applies migrations at startup, and Hibernate uses `ddl-auto: validate` to check the mappings against the schema.

- [V1](src/main/resources/db/migration/V1__init_schema.sql) creates the schema, constraints, and initial indexes.
- [V2](src/main/resources/db/migration/V2__add_comment_replies_index.sql) adds the `(parent_comment_id, created_at, id)` index for reply pagination.

## Getting Started

### Local Development

Prerequisites are JDK 21 and Docker with Compose. Copy [.env.example](.env.example) to `.env` if needed, then set `POSTGRES_PASSWORD`. For an existing PostgreSQL volume, use the database name and credentials with which it was initialized. Use shell-compatible quoting in `.env` for the commands below.

```sh
docker compose up -d postgres

set -a
. ./.env
set +a
export SPRING_DOCKER_COMPOSE_ENABLED=false
export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:${POSTGRES_PORT:-5433}/${POSTGRES_DB:-content_engine_db}"
export SPRING_DATASOURCE_USERNAME="${POSTGRES_USER:-engine_user}"
export SPRING_DATASOURCE_PASSWORD="$POSTGRES_PASSWORD"

./mvnw spring-boot:run
```

The API is available at `http://localhost:8080/api/v1` by default.

### Docker

After configuring `.env`, start both services:

```sh
docker compose --profile app up --build
```

The multi-stage image builds the application with Maven and runs it on Java 21 as a non-root user. Compose waits for PostgreSQL to become healthy. The app uses the internal `postgres` hostname, and Spring Boot's Docker Compose integration is disabled inside the image. PostgreSQL data persists in the `engine_postgres_data` named volume. The application is published on loopback at `APP_PORT` (default `8080`).

## API Testing with Bruno

The [OpenCollection YAML collection](api-requests/opencollection.yml) contains 68 requests covering all 23 endpoints. It exercises success and error responses, ownership checks, pagination, and the post and comment lifecycles. Response scripts pass generated IDs, slugs, and cursors between requests.

Follow the [Bruno guide](api-requests/README.md) to start a disposable PostgreSQL instance and run the application with the `seed` profile. That profile inserts synthetic users, posts, and tags and includes repeated publication timestamps for cursor testing. Select the `Local` environment, then run:

```sh
cd api-requests
bru run --env Local
```

The workflow creates and deletes test records, so run it only against a disposable database.

## Known Limitations

- **Authentication and authorization.** Ownership checks compare resource ownership with a caller-supplied user ID. No authenticated principal verifies that identity, so these checks do not provide a security boundary.
- **Likes under concurrent writes.** The composite key prevents duplicate like rows, but simultaneous toggles by the same user can conflict. Deleting a user cascades to their like rows and can leave stored counters on other users' posts out of sync.
- **Search.** The feed uses substring matching with SQL `LIKE`. It has no full-text index or relevance ranking.
