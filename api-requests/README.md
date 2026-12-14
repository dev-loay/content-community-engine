# Bruno API collection

Open `api-requests` in a Bruno release that supports OpenCollection YAML. Select **Local** and use a disposable PostgreSQL database seeded with the `seed` profile. The collection writes and deletes synthetic records.

## Run against an isolated database

From the repository root, start a fresh PostgreSQL container for the test. The port is bound to loopback and the container is removed when stopped.

```sh
docker run --rm -d --name community-bruno-test -p 127.0.0.1:55433:5432 \
  -e POSTGRES_DB=community_bruno_test -e POSTGRES_HOST_AUTH_METHOD=trust postgres:16-alpine
docker exec community-bruno-test pg_isready -U postgres -d community_bruno_test
```

Once PostgreSQL is ready, start the app against that database.

```sh
SPRING_DOCKER_COMPOSE_ENABLED=false SERVER_PORT=8081 \
SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:55433/community_bruno_test \
SPRING_DATASOURCE_USERNAME=postgres SPRING_DATASOURCE_PASSWORD='' \
./mvnw spring-boot:run -Dspring-boot.run.profiles=seed
```

Run the whole collection in order **Users → Tasks → Posts → Comments → Cleanup**. Request scripts retain IDs, slugs, and cursors as runtime variables. For manual runs in the same session, start with both user creation requests and run each prerequisite before its dependent request. Run both feed cursor requests against the fresh seeded feed before creating any extra published fixtures.

The **Comments** folder uses its own published post to test top-level comments, replies, both cursor directions, ownership, validation, and deletion. Its last request removes that post. To run just these requests in Bruno, create both test users first, run **Comments** in order, then delete the two test users.

```sh
cd api-requests
bru run --env Local
```

Requests expecting `400`, `403`, `404`, or `409` are intentional and assert the problem response. Ownership checks use two generated users and cover the service's ID comparison. Cleanup removes generated records only. Stop the app and run `docker stop community-bruno-test` when finished.

[Bruno YAML reference](https://github.com/bruno-collections/ai-assistant-prompts/blob/main/prompts/general/bruno-ai-context.md) · [OpenCollection specification](https://spec.opencollection.com/)
