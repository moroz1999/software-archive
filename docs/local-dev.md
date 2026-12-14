# Local Development

Infrastructure and the frontend dev server run in Docker; the backend runs on the host (IDE or `./mvnw spring-boot:run`) for fast restarts and debugging.

```bash
docker compose up -d
cd backend && ./mvnw spring-boot:run                                       # empty database
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=fixtures   # with fixture data
```

The same through the root `Makefile`: `make up`, `make run`, `make run-fixtures` (cleans the build first, so a renamed fixture file left in `target/` is not applied); `make wsl-up` for a backend inside WSL; `make` lists everything.

A database once seeded with fixtures keeps them and still starts without the profile.

| Service | URL |
|---|---|
| Frontend (Vite, hot reload) | http://localhost:5173 |
| Backend REST API | http://localhost:8080/api/... |
| PostgreSQL | `localhost:5432`, database `mydb` |
| Typesense | http://localhost:8108/health |
| Mailpit: every letter the backend sends | http://localhost:8025 |

The frontend dev server proxies `/api` to the backend at `API_PROXY_TARGET` (from `.env`, default `http://host.docker.internal:8080`). Docker Desktop's `host.docker.internal` is the Windows host and does not reach a backend running inside WSL; then point the proxy at the WSL address before starting the containers (it changes after a restart):

```bash
./scripts/wsl-api-target.sh && docker compose up -d frontend
```

The backend connects to PostgreSQL on `localhost:5432` and applies Flyway migrations on start. Spring DevTools restarts the application when compiled classes change.

The AI assistant asks OpenAI with the key in the `OPENAI_API_KEY` environment variable of the backend: `make run` takes it from the git-ignored `.env`; a backend started from the IDE needs it in its run configuration; without it the assistant answers that it is not configured, and the rest of the archive works as ever. The tests never ask OpenAI.

Analytics (PostHog) is on only when `frontend/.env` sets `VITE_PUBLIC_POSTHOG_PROJECT_TOKEN` and `VITE_PUBLIC_POSTHOG_HOST` (`frontend/.env.example`); without them the dev server warns in the browser console and the site works without analytics.

On start the backend also builds the search collections in Typesense when there are none yet; `make reindex` starts it building them anew from the database (`--search.rebuild=true`). Without Typesense the backend still starts and saves edits; the search catches up once Typesense is back ([features/search.md](features/search.md)).

Uploaded files live in `upload` at the root of the repository: screenshots in `upload/images` (`screenshots.storage-path`), release archives in `upload/releases`, manuals in `upload/manuals`, outside the containers and git: all are business data like the database, so keep and back them up together with it ([features/screenshots.md](features/screenshots.md#storage)). The fixtures profile puts the fixture pictures, archives and manuals there.

Check the database from the container:

```bash
docker exec software-archive-postgres-1 psql -U myuser -d mydb -c '\dt'
```
