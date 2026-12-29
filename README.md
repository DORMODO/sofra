# Sofra

[![Open the live demo](https://img.shields.io/badge/Live_demo-Open_Sofra-125644?style=for-the-badge)](https://sofra-dormodo.youssef-7213.chatgpt.site)  **[Try Sofra in your browser](https://sofra-dormodo.youssef-7213.chatgpt.site)** · [Explore the live API](https://sofra-dormodo.youssef-7213.chatgpt.site/api/restaurants?order=rating&size=3)

[![Sofra restaurant guide on desktop and mobile with the technology stack](docs/sofra.png)](https://sofra-dormodo.youssef-7213.chatgpt.site)

[![Verify](https://github.com/DORMODO/sofra/actions/workflows/verify.yml/badge.svg)](https://github.com/DORMODO/sofra/actions/workflows/verify.yml)
[Desktop preview](docs/desktop.png) · [Mobile preview](docs/mobile.png) · [API examples](postman/Restaurant.postman_collection.json) · [Run locally](#local-demo)

Find nearby restaurants in Cairo, compare ratings, and write a review. Try searching for **Italian**, open **Forno Rosso**, and submit a sample review. No account required.

**Live demo** · The exported Next.js interface talks to a [Cloudflare Worker API](live/api.mjs). It handles search, distance and rating filters, and review changes for six fictional restaurants. Your review stays in this browser for up to 24 hours in a first-party cookie. Use sample text only. For location-based results outside Cairo, try [a sample search centered on Zamalek](https://sofra-dormodo.youssef-7213.chatgpt.site/api/restaurants?order=nearest&latitude=30.062&longitude=31.216&radius=20).

**Full application** · [Run locally](#local-demo) for the Java 21 and Spring Boot backend with Elasticsearch, Keycloak sign-in, restaurant management, and image uploads. These services are separate from the public sandbox.

| Backend feature | Implementation |
| --- | --- |
| Search | [RestaurantSearch](src/main/java/dev/dormodo/restaurant/services/RestaurantSearch.java) combines fuzzy text matching, geo-distance queries, and rating filters. |
| Authorization | [CatalogService](src/main/java/dev/dormodo/restaurant/services/CatalogService.java) checks ownership against the signed-in user for every edit and delete. |
| Error responses | [CatalogErrors](src/main/java/dev/dormodo/restaurant/controllers/CatalogErrors.java) turns validation and concurrency errors into structured HTTP responses. |
| Automated checks | [GitHub Actions](.github/workflows/verify.yml) builds both apps and runs tests against disposable Elasticsearch and Keycloak containers. |

Based on the **Devtiro Restaurant Review App** tutorial and client, copyright 2025 Devtiro Ltd. See [LICENSE](LICENSE). This version adds the catalog API, search, ownership checks, authenticated photo display, local setup, and automated tests.

## Behind a search in the Spring Boot application

A visitor can search for Egyptian food, set a minimum rating, and choose **Near me**. The browser requests location only on demand. The API combines an Elasticsearch multi-match query with rating and geo-distance filters. Filtering and sorting happen before pagination.

```sh
curl 'http://127.0.0.1:8080/api/restaurants?q=Egyptian&minRating=4&latitude=30.06&longitude=31.22&radius=20&order=nearest'
```

| Design choice | Why it matters |
| --- | --- |
| Embedded reviews | One document write saves a changed review and its recalculated average together. Large review histories would increase write costs. |
| Optimistic concurrency | Elasticsearch sequence numbers and primary terms protect overlapping read-modify-write operations. A conflict returns HTTP 409 so the client can reload. |
| Ownership | The API reads the author ID from the verified JWT subject. A restaurant creator cannot edit a review by another user. |
| Validation | Invalid input returns a ProblemDetail response. Field errors are keyed by paths such as `address.city`, without echoing submitted values. |
| Integration testing | [CatalogIT](src/test/java/dev/dormodo/restaurant/CatalogIT.java) drives a real HTTP authorization-code flow with PKCE, two disposable users and isolated search data. |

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

Search by name or cuisine with `q`, filter with `minRating`, and optionally supply all of `latitude`, `longitude`, and `radius` in km. Choose `order=relevance` (default), `order=rating` (highest first) or `order=nearest` (requires coordinates and radius). Lists accept `page` starting at 1 and `size` from 1 to 100 within the first 10,000 results. Sort reviews by `datePosted,desc` or `rating,asc` in either direction. PUT replaces editable fields. Omit photoIds to preserve existing photos. An empty array clears the links. Deleting a restaurant also removes its reviews. Uploaded files stay on disk.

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
4. Build the API and start the demo from the repository root once Elasticsearch is ready.

```sh
mvn -B verify
java -jar target/restaurant-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

The demo profile inserts six fictional restaurants and sample reviews into an empty `sofra-demo-v1` index. Omit the profile flag for the regular `restaurant-portfolio-v1` catalog. Both profiles share the upload directory.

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

To run only the photo demo, start Keycloak and use `--spring.profiles.active=photos` as the only profile argument to the Java command. This disables the catalog and Elasticsearch repositories.

## Render deployment

[Deploy the Spring Boot preview to Render](https://dashboard.render.com/blueprint/new?repo=https://github.com/DORMODO/sofra)

The [Blueprint](render.yaml) declares one free Docker web service with a health check at `/healthz`. The multi-stage build exports Next.js pages and packages the Java API. Spring Boot serves both from one origin. The `render` profile uses an in-memory restaurant catalog and private, browser-scoped sample reviews. It does not provision a database, Elasticsearch, Keycloak or persistent disk. Deploys are manual.

To test the image locally, run `docker build -t sofra-preview .` followed by `docker run --rm -p 127.0.0.1:10000:10000 sofra-preview` and open http://localhost:10000.
