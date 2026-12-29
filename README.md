# Restaurant Review

Browse and search restaurants, add opening hours and map coordinates, upload photos, and review a visit. The Next.js client calls a Spring Boot API through a same-origin proxy. Elasticsearch stores restaurant documents with embedded reviews. Keycloak issues access tokens through the authorization code flow with PKCE.

Based on the **Devtiro Restaurant Review App** tutorial and client, copyright 2025 Devtiro Ltd. See [LICENSE](LICENSE). This version adds the catalog API, search, ownership checks, authenticated photo display, local setup, and automated tests.

## API guide

Open [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) or [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs) after startup.

| Path under /api | Public | Signed in |
| --- | --- | --- |
| /restaurants | GET list or search | POST create |
| /restaurants/{id} | GET details | PUT or DELETE by creator |
| /restaurants/{id}/reviews | GET list | POST a rating from 1 to 5 with text |
| /restaurants/{id}/reviews/{reviewId} | GET review | PUT or DELETE by author |
| /photos | — | POST multipart field `file` |
| /photos/{filename} | — | GET PNG or JPEG |

Search by name or cuisine with `q`, filter with `minRating`, and optionally supply all of `latitude`, `longitude`, and `radius` in km. Lists accept `page` starting at 1 and `size` from 1 to 100 within the first 10,000 results. Sort reviews by `datePosted,desc` or `rating,asc` in either direction. PUT replaces editable fields. Omit photoIds to preserve existing photos. An empty array clears the links. Deleting a restaurant also removes its reviews. Uploaded files stay on disk.

This is a local demo. Use sample data only. Photos are limited to 5 MiB and 16 million pixels. Anyone signed in with a filename can view that image. The development stack uses HTTP and an unsecured Elasticsearch node on loopback. Review dependencies, storage policies and authentication settings before hosting.

## Verification

Use JDK 21 and Maven 3.9 or later. The first command runs the photo and catalog service tests and packages the API. The second uses Docker to start disposable Elasticsearch and Keycloak instances, import two temporary users, complete PKCE over HTTP, and exercise the running API. It requires no local realm setup.

```sh
mvn -B clean verify
mvn -B -Dapi.version=1.44 -Dtest=CatalogIT test
```

## Local demo

Use Docker Compose v2 or later, Node.js 24 and npm. Leave the original restaurant stack stopped to avoid port conflicts. This Compose project uses its own volume names.

1. Copy `.env.example` to `.env` and set a unique local Keycloak admin password. Keep it untracked.
2. Start the search and identity services from the repository root.

```sh
docker compose up -d keycloak elasticsearch
```

3. On the first start of a fresh volume, Keycloak imports [the realm configuration](dev/restaurant-realm.json). Open http://localhost:9090 and sign into the admin console. In `restaurant-review`, create a local demo user and set a non-temporary password under Credentials. The browser client uses authorization code with PKCE. There are no bundled user passwords.
4. Start the API from the repository root.

```sh
java -jar target/restaurant-0.0.1-SNAPSHOT.jar
```

5. In a separate terminal, start the web client.

```sh
cd frontend
cp .env.example .env.local
npm ci
npm run build
npm run start -- --hostname 127.0.0.1
```

6. Open http://localhost:3000 using the hostname `localhost` so that the login redirect matches. Sign in as the demo user. Create a restaurant, then open it and write a review. The standalone image demo is at /admin.
7. Stop the app processes with Ctrl+C. Use `docker compose --profile tools down` from the repository root to stop the demo services while preserving their volumes.

## Postman

Import [the collection](postman/Restaurant.postman_collection.json). Set `accessToken` locally to a short-lived realm access token. Select a local PNG or JPEG in the upload request. The collection stores created IDs for later requests. It omits automated deletes. Keep tokens out of exports and Git.

To run only the photo demo, start Keycloak and append `--spring.profiles.active=photos` to the Java command. This disables the catalog and Elasticsearch repositories.
