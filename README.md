# Restaurant Review • Photo API

A Java 21 and Spring Boot learning project built around an authenticated photo workflow. A Next.js client at `/admin` lets a signed-in user upload an image and retrieve it using the returned filename.

This repository builds on the **Devtiro Restaurant Review App** tutorial and client, copyright 2025 Devtiro Ltd. The original MIT notice is included in [LICENSE](LICENSE). The focused additions here cover photo retrieval, image validation, isolated integration tests, TypeScript fixes, and local development configuration.

## What works

| Request | Expected result |
| --- | --- |
| POST /api/photos with multipart field `file` | 200 with `url` (a generated filename) and `uploadDate` |
| GET /api/photos/{filename} | 200 with the original PNG or JPEG bytes |
| Missing or invalid bearer token | 401 |
| Empty or unreadable image | 400 |
| Unknown image filename | 404 |

The image limit is 5 MiB and 16 million pixels. Any authenticated user with the filename can retrieve a photo. Images live under `uploads/` by default. Use sample images only.

**Scope.** Restaurant and review entities, repository queries, and frontend screens are present. Restaurant CRUD, ratings and search do not yet have working HTTP controllers. Start at `/admin` for the photo demo. This is a local exercise. Keep the services on loopback and review the pinned dependencies before any public deployment.

## Verify the API without Docker

Use JDK 21 and Maven 3.9 or later from the repository root.

```sh
mvn -B clean verify
```

Seven MockMvc integration tests exercise the Spring security chain and a temporary storage directory. Authenticated tests use Spring Security's test JWT support. The `photos` profile turns off Elasticsearch repositories. The tests do not contact an identity provider.

## Run the photo demo

Use Docker Compose v2 or later, Node.js 24 and npm. Leave the original restaurant stack stopped to avoid port conflicts. This Compose project uses its own volume names.

1. Copy `.env.example` to `.env` and set a unique local Keycloak admin password. Keep it untracked.
2. Start the identity provider from the repository root.

```sh
docker compose up -d keycloak
```

3. On the first start of a fresh volume, Keycloak imports [the realm configuration](dev/restaurant-realm.json). Open http://localhost:9090 and sign into the admin console. In `restaurant-review`, create a local demo user and set a non-temporary password under Credentials. The browser client uses authorization code with PKCE. There are no bundled user passwords.
4. Start the API from the repository root.

```sh
java -jar target/restaurant-0.0.1-SNAPSHOT.jar --spring.profiles.active=photos
```

5. In a separate terminal, start the web client.

```sh
cd frontend
cp .env.example .env.local
npm ci
npm run build
npm run start -- --hostname 127.0.0.1
```

6. Open http://localhost:3000/admin using the hostname `localhost` so that the login redirect matches. Sign in as the demo user. Upload a PNG or JPEG and click Retrieve. The client uses the returned filename.
7. Stop the app processes with Ctrl+C. Use `docker compose --profile tools down` from the repository root to stop the demo services while preserving their volumes.

## Postman

Import [the collection](postman/Restaurant.postman_collection.json). The first request is anonymous. For the other requests set a local, unshared variable named `accessToken` to a short-lived access token for this realm. Select an image in the multipart body of request 02. The collection saves the returned filename for request 03. Keep tokens out of exports and Git.

## Optional data layer

To explore repository initialization, start Elasticsearch with `docker compose up -d elasticsearch` and run the JAR without the photos profile once Elasticsearch is ready. Kibana is optional via `docker compose --profile tools up -d kibana`. These extra services use more memory. The default API port is 8080, Elasticsearch 9200, Kibana 5601 and Keycloak 9090. Elasticsearch in this Compose file is for local development with security disabled. DBeaver is not required for the photo workflow.

## Next development milestones

1. Add a restaurant create/read API with DTO validation, authenticated ownership and integration tests.
2. Connect the existing rating and geo-distance queries to HTTP endpoints and test against an isolated search index.
3. Implement review authorization and test the complete browser login and review flow.
