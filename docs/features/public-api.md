# Public API

Read-only access for outside readers ([domain/public-api.md](../domain/public-api.md)), served under `/api/public/v1`, apart from the API of the site, which follows the frontend and may change with it.

## Module

- `publicapi` is a module of its own, built like any other ([backend.md](../backend.md)): controllers in `web`, a query and its handler per call in `app`, read models and read repositories in `read`, plain SQL through `JdbcClient` in `infra`. It reads the tables of the other modules directly and reuses the shared SQL of their read sides (`MainNameSql`, `ReleaseDateSql`); it never shares their read models or DTOs, so a change of the site never changes this contract.
- Names in several languages are read as one JSON object per owner (`PublicSql.names`) and given by the codes of the languages.
- The page is the value object `PublicPage`: its number from 0 and its size, 50 by default and at most 100; a size out of bounds answers `400 page.size-invalid`. Every list is ordered by id.
- Credits are given as stored, one per person, group or label, without the joining of an owner's credit with their label's that the site shows.
- The addresses of pictures, manuals, release archives and files are those the site already serves, from the root of the site: pictures through Caddy from the uploads ([screenshots.md](screenshots.md#serving)), manuals by their endpoint ([manuals.md](manuals.md#rest)), archives and files by the release endpoints ([release-files.md](release-files.md#rest)).
- The tree of files of a release is `null` without an archive and while the archive waits for parsing.
- Every entry, in lists and on its own, gives `modifiedAt`, the moment it was last changed ([journal.md](journal.md)); categories give it on their own only. `modifiedSince` is an ISO 8601 moment (`2024-01-01T00:00:00Z`), inclusive (`modified_at >= :since`, `PublicSql.changedSince`); anything else answers `400`.

## REST

| Call | Answer | Errors |
|---|---|---|
| `GET /software?platform=&modifiedSince=&page=&size=` | page of software | `400` for a bad page, `400 platform.unknown` |
| `GET /software/{id}` | the software with its releases, credits, pictures, manuals, links, lineage, origins | `404 software.not-found`, `400` for a malformed id |
| `GET /releases?software=&platform=&modifiedSince=&page=&size=` | page of releases | `400` for a bad page, `400 platform.unknown` |
| `GET /releases/{id}` | the release with its credits, pictures, archive and tree of files | `404 release.not-found`, `400` |
| `GET /people`, `/groups`, `/labels` (`modifiedSince`, `page`, `size`) | pages under main names | `400` for a bad page |
| `GET /people/{id}`, `/groups/{id}`, `/labels/{id}` | the entry with labels, members, groups, locations, origins | `404 author.not-found` / `group.not-found` / `label.not-found`, `400` |
| `GET /categories` | the whole tree in its order | — |
| `GET /categories/{id}` | the category with its parent and subcategories | `404 category.not-found`, `400` |
| `GET /events?modifiedSince=&page=&size=` | page of events | `400` for a bad page |
| `GET /events/{id}` | the event with its places, compos and results | `404 event.not-found`, `400` |

## OpenAPI document

- springdoc makes two documents apart, each of its own paths and DTOs: the group `site` (`/v3/api-docs/site`, every `/api/**` path but the public ones), from which the frontend is typed, and the group `public` (`OpenApiConfig`). There is no document of everything together.
- The public API serves its document for download at `/openapi.json` and `/openapi.yaml`. It carries the sets of values its DTOs refer to (`OpenApiConfig.PUBLIC_VALUE_SETS`; `PublicApiContractIT` fails on a reference to a schema it lacks) and the server `/`, so that its addresses are from the root of whichever site serves it.
- The current document is kept in `backend/public-api/openapi.json`, so every change of the contract shows in review; `PublicApiContractIT` fails while it is stale, and `make api-types` writes it.
