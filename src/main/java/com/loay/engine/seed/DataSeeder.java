package com.loay.engine.seed;

import com.loay.engine.entity.enums.PostStatus;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
@Profile("seed")
public class DataSeeder implements CommandLineRunner {

    private static final int USER_COUNT = 50;
    private static final int PUBLISHED_COUNT = 500;
    private static final int DRAFT_COUNT = 50;
    private static final int POSTS_PER_PUBLICATION_TIME = 40;
    private static final LocalDateTime FIRST_PUBLICATION = LocalDateTime.of(2025, 1, 15, 12, 0);
    private static final LocalDateTime POST_CREATION = FIRST_PUBLICATION.minusDays(1);

    private static final List<Topic> TOPICS = List.of(
            new Topic("java", "Java", "Compare records with immutable classes for API responses."),
            new Topic("spring", "Spring Boot", "Bind application properties and validate configuration at startup."),
            new Topic("postgresql", "PostgreSQL", "Inspect an execution plan before changing an index."),
            new Topic("hibernate", "Hibernate", "Measure lazy association loading with SQL statistics."),
            new Topic("jpa", "JPA", "Use a Criteria query to combine optional predicates."),
            new Topic("sql", "SQL", "Use window functions to rank items within each category."),
            new Topic("pagination", "Pagination", "Use a composite cursor when several rows share a timestamp."),
            new Topic("search", "Search", "Compare title matches with terms found only in the body."),
            new Topic("testing", "Testing", "Build a fixture that covers empty results and page boundaries."),
            new Topic("docker", "Docker", "Persist container data with a named volume."),
            new Topic("rest", "REST APIs", "Return a consistent problem detail for invalid input."),
            new Topic("performance", "Performance", "Measure query counts and response times independently."),
            new Topic("caching", "Caching", "Set expiration according to how often data changes."),
            new Topic("transactions", "Transactions", "Check rollback behavior when a write fails midway."),
            new Topic("indexing", "Indexing", "Choose a column order that matches the filter and sort."),
            new Topic("flyway", "Flyway", "Verify the migration history before deploying a schema change."),
            new Topic("validation", "Validation", "Combine field constraints with service-level rules."),
            new Topic("observability", "Observability", "Correlate a slow request with its database spans."),
            new Topic("concurrency", "Concurrency", "Use a unique constraint to protect simultaneous inserts."),
            new Topic("batch-fetching", "Batch Fetching", "Load several lazy collections with one grouped query."),
            new Topic("architecture", "Architecture", "Keep domain rules close to the operations they govern."),
            new Topic("security", "Security", "Check ownership before updating a resource."),
            new Topic("json", "JSON", "Represent an empty collection consistently in an API response."),
            new Topic("maven", "Maven", "Resolve dependency versions through dependency management."),
            new Topic("mapping", "DTO Mapping", "Map an entity association to a compact response field."),
            new Topic("logging", "Logging", "Add request identifiers to make related events searchable."),
            new Topic("http", "HTTP", "Use status codes to distinguish missing and invalid resources."),
            new Topic("unicode", "Unicode", "Search Arabic text such as قاعدة البيانات and compare case folding."),
            new Topic("data-modeling", "Data Modeling", "Represent reusable labels with a join table."),
            new Topic("connection-pooling", "Connection Pooling", "Measure pool saturation under concurrent requests.")
    );

    private static final List<String> TITLE_PATTERNS = List.of(
            "Practical guide to %s",
            "Common mistakes in %s",
            "A checklist for %s",
            "Troubleshooting %s",
            "Design notes on %s"
    );

    private final JdbcTemplate jdbc;

    public DataSeeder(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List<UUID> authors = insertUsers();
        jdbc.batchUpdate(
                "INSERT INTO tags (name) VALUES (?) ON CONFLICT (name) DO NOTHING",
                TOPICS.stream().map(topic -> new Object[]{topic.tagName()}).toList()
        );
        insertPosts(authors);
    }

    private List<UUID> insertUsers() {
        List<UUID> authors = new ArrayList<>(USER_COUNT);
        List<Object[]> users = new ArrayList<>(USER_COUNT);
        for (int i = 1; i <= USER_COUNT; i++) {
            String username = String.format(Locale.ROOT, "seed-feed-user-%02d", i);
            UUID id = UUID.nameUUIDFromBytes(username.getBytes(StandardCharsets.UTF_8));
            authors.add(id);
            users.add(new Object[]{id, username, username + "@example.invalid", POST_CREATION.minusDays(1)});
        }

        jdbc.batchUpdate("""
                INSERT INTO users (id, username, email, created_at)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (id) DO NOTHING
                """, users);
        return authors;
    }

    private void insertPosts(List<UUID> authors) {
        List<Object[]> posts = new ArrayList<>(PUBLISHED_COUNT + DRAFT_COUNT);
        for (int i = 0; i < PUBLISHED_COUNT + DRAFT_COUNT; i++) {
            int topicIndex = i % TOPICS.size();
            Topic topic = TOPICS.get(topicIndex);
            String titlePattern = TITLE_PATTERNS.get((i / TOPICS.size()) % TITLE_PATTERNS.size());
            String title = titlePattern.formatted(topic.title()) + " #" + (i + 1);
            Topic relatedTopic = TOPICS.get((topicIndex + 7) % TOPICS.size());
            String content = topic.scenario() + " Related exercise: " + relatedTopic.scenario();

            boolean published = i < PUBLISHED_COUNT;
            LocalDateTime publishedAt = published
                    ? FIRST_PUBLICATION.minusMinutes(i / POSTS_PER_PUBLICATION_TIME)
                    : null;
            PostStatus status = published ? PostStatus.PUBLISHED : PostStatus.DRAFT;
            String slug = String.format(Locale.ROOT, "seed-feed-post-%03d", i + 1);
            posts.add(new Object[]{
                    authors.get(i % authors.size()), slug, title, content, status.name(),
                    publishedAt, POST_CREATION, published ? publishedAt : POST_CREATION,
                    topic.tagName(), relatedTopic.tagName(), TOPICS.get((topicIndex + 13) % TOPICS.size()).tagName()
            });
        }

        jdbc.batchUpdate("""
                WITH inserted_post AS (
                    INSERT INTO posts (user_id, slug, title, content, status, published_at, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT (slug) DO NOTHING
                    RETURNING id
                )
                INSERT INTO post_tags (post_id, tag_id)
                SELECT inserted_post.id, tags.id
                FROM inserted_post CROSS JOIN tags
                WHERE tags.name IN (?, ?, ?)
                """, posts, new int[]{
                Types.OTHER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                Types.TIMESTAMP, Types.TIMESTAMP, Types.TIMESTAMP,
                Types.VARCHAR, Types.VARCHAR, Types.VARCHAR
        });
    }

    private record Topic(String slug, String title, String scenario) {
        String tagName() {
            return "seed-" + slug;
        }
    }
}

