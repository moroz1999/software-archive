# Testing

All development is test-driven: **Red → Green → Refactor**.

1. **Red** — write a test for the next piece of behaviour and run it. It must fail, and for the expected reason (an assertion, not a compilation or setup error).
2. **Green** — write the minimum production code that makes it pass.
3. **Refactor** — clean up code and tests with all tests green.

No production code is written without a failing test that requires it. A bug fix starts with a test that reproduces the bug.

Every feature is tested on the happy path AND on every error path it can produce — see [error-handling.md](error-handling.md#tests).

Tests describe behaviour, not implementation: assert on results and visible effects, not on internal calls.

## Backend

JUnit 5 with `spring-boot-starter-test`.

- `*Test` — unit and slice tests, no database. Includes the ArchUnit architecture rules. Run: `cd backend && ./mvnw test` (single test: `-Dtest=ClassName`).
- `*IT` — integration tests against the whole application, its PostgreSQL and its Typesense. Run with everything else: `cd backend && ./mvnw verify` (single test: `-Dit.test=ClassName`). They never touch the dev database or search.
  - A test is marked `@IntegrationTest`, the one configuration they share, so the Spring context starts once and every test reuses it. A test that needs something of its own (a fake source site, a mail catcher, other limits) adds it and gets a context of its own; keep those few.
  - Each test JVM has one throwaway PostgreSQL and one Typesense (Testcontainers), started once and shared by all its contexts. The profile `fixtures` uses a database and a Typesense of its own, so the fixture data set never reaches the other tests.
  - A test either rolls back (`@Transactional`) or commits; after a class that commits, its database is reset to what the migrations make of it (`ResetDatabaseAfterCommittingTests`), so no class depends on what another left behind.
  - Test classes run in 4 parallel JVMs (`-Dit.forks=N` changes that; `-Dit.forks=1` runs them one by one, which also shows a test that depends on another).
  - `OpenApiContractIT` checks that the OpenAPI document the frontend is typed from is the current one ([backend.md](backend.md#the-rest-contract-openapi)); `PublicApiContractIT` does the same for the kept document of the public API ([features/public-api.md](features/public-api.md)).
  - Test settings are in `src/test/resources/config/application.properties`: the search worker is off its schedule there, so a test drives it; Typesense fails a call at once instead of retrying.

| Layer | Test |
|---|---|
| Domain model and domain services | Plain unit tests, no Spring context |
| Use cases | Unit tests with in-memory fakes of the domain repository interfaces |
| Controllers | `@WebMvcTest` slice with the use case mocked; asserts HTTP status and JSON |
| Repository implementations | `@IntegrationTest` against PostgreSQL with Flyway migrations applied |

## Frontend

Vitest + React Testing Library. Tests sit next to the code: `{Component}.test.tsx`.
Tests run inside the `frontend` container, which owns `node_modules`: `docker compose exec frontend npm test`.
- Network is stubbed with the helpers from `shared/lib/test` (`stubFetch` answers in order, `stubFetchRoutes` by URL for blocks loading in parallel; `json`, `pageResponse`); test data is declared in the test itself — domain data never goes to `shared`.
- The mocks of these helpers see each call as the path with its query and how it was sent (method, headers, the text of a JSON body, the form of a multipart one), though the API client sends a `Request`. A Request of Node cannot read the Blobs of jsdom, so `vitest.setup.ts` makes every Request keep the form it was made with (`keepSentForms`), and a test reads that.
- An answer a test gives is the whole DTO of the contract (`satisfies components['schemas'][…]` where it is declared): the client checks no shape, so a missing field would break the test, not the code. A test of a malformed answer checks only a value the model refuses (an id that is no id, a type nobody knows).
- Components that load or change data are rendered with `renderWithQueries(ui)` (`shared/lib/test`): every test gets a fresh query client, so no cache leaks between tests. Page tests create the client themselves and pass it to the route loader and to `renderWithQueries`.
- System error paths are tested by subscribing with `subscribeSystemErrors` or by rendering `App`, which mounts the error dialog.
Query elements the way a user finds them (role, label, text), not by CSS class or test id when an accessible query exists.
- Exception: design system atoms (`shared/ui`) promise markup — the element, its classes, its attributes — so their tests may read the rendered DOM node and its classes (CSS module class names are not scoped in tests).
- Pages are tested through a memory router with their real loader, so the preload window is part of the test: data in time means no skeleton, a slow call means a skeleton first. The first import of a lazy page compiles all its code, which takes about a second, so `vitest.setup.ts` lets the queries that wait for what a page shows wait 3 s.
- Timers, animation frames and intersection are faked where behaviour depends on them (`vi.useFakeTimers`, a stubbed `IntersectionObserver`).
- The minimum skeleton time is 0 in tests (`vitest.setup.ts` mocks `shared/lib/loading/skeleton-timing`), so a block test does not wait for it; a test of that hold unmocks it in a file of its own, `{Component}.hold.test.tsx`.
- Network helpers also include `stubFetchAround`: it answers the calls every page makes (the platform switch, a lazy block) by URL, and the others in order.
- The local Stylelint plugin is tested by linting code snippets as files (`frontend/stylelint/*.test.js`).

## Fixtures

Fixtures are the shared data set for e2e tests and for working with a filled local database.

- **Every feature adds fixtures for the data it introduces**, in the same task, so its e2e scenarios have something to work with.
- One file per domain: `backend/src/main/resources/db/fixtures/R__{n}_{domain}.sql` (Flyway repeatable migrations). Flyway applies them in the order of their names, so `{n}` puts a domain after the ones its rows refer to (authors' locations refer to geo).
- Fixtures are applied only with the `fixtures` profile, on top of the schema migrations.
- Rows have fixed UUIDs so tests can reference them; large sets (geo, authors) derive them by a rule written at the top of the file, and are written as `INSERT … ON CONFLICT (id) DO UPDATE`: editing a fixture file re-applies it without duplicates.
- `FixturesIT` checks that the data set loads and is served by the API; extend it when a domain gets fixtures.
