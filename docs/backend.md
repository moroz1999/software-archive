# Backend

Spring Boot 3, Java 21, PostgreSQL, Maven wrapper (`backend/mvnw`).

## Architecture: DDD

Each domain is a package under `com.archive.backend`. A request passes four roles, always in this order:

**Controller → Use case → Domain service / domain model → Repository**

### Controllers (`web`)
- Endpoints follow the frontend's logical calls: one endpoint per logical block of a view, not one per page (see [data-loading.md](data-loading.md)).
- HTTP only: read the request, call exactly one use case, map the result to a DTO.
- No business logic, no transactions, no repository access, no JPA entities.
- DTOs are records in `web/dto`; domain → DTO mapping is a MapStruct mapper in `web/mapper`.
- A controller that answers with names kept in several languages takes a `Language` argument: the language of the content asked for by `Accept-Language` ([features/localization.md](features/localization.md)).

### Use cases (`app`)
- One use case per user action: an input record and its handler with a `handle` method. The input is either
  - a **command** (`CreateSoftwareCommand` + `CreateSoftwareHandler`) — changes state: loads domain entities through their repository, lets them apply the rules, saves them; it never touches the read side. A command returns nothing, or what its work produced, as the id of the entity it creates;
  - or a **query** (`GetSoftwareQuery` + `GetSoftwareHandler`) — reads: asks the read repository and returns a read model; `handle` is `@Transactional(readOnly = true)`. Of the domain it uses only value objects and business exceptions, never entities or repositories.
- Owns the transaction boundary.
- What a command returns is read from what its work produced: the entity it created or changed (`software.getId()`), what the domain handed back (`software.addRelease(…)` returns the release added), what the storage wrote (`INSERT … RETURNING id`). Never what its command brought (`return c.code();`), nor a value the handler made itself and passed on (`return id;` after `new Software(id, …)`): the entity, its factory or the storage may have made something else of it, and the answer would guess.
- Holds no business rules itself — they live in the domain.
- Publishes the domain events of the aggregates it saved (`pullEvents()`) through Spring's `ApplicationEventPublisher`. Another module answers with a use case of its own: a handler with an `@EventListener` method, run synchronously in the transaction of the change, so the change and the answer commit or roll back together. Thus a module answers a change of another without that one knowing it: a moved category (`CategoryMoved`) recategorizes software.
- Work that must never undo the change it follows answers with `@TransactionalEventListener(phase = AFTER_COMMIT)` and runs in a transaction of its own (`REQUIRES_NEW`); it catches and logs its failures, because the change has already committed. Parsing a stored release file is such work.

### Domain services and model (`domain`)
- Business rules belong to the domain model first. A domain service holds a rule only when it does not belong to a single entity.
- An invariant of an entity that needs data outside its aggregate (a reference book) is never checked by the use case. A factory domain service checks that data once and builds an **always-valid value object** nothing else can build; the entity accepts only that value object and checks the rest itself, so the type holds the invariant and no use case can forget it. Example: `HardwareSets` builds a `HardwareSet`, and `Software` keeps the hardware of every release on its own platform.
- Such data comes through a port declared in `domain` and named after what it is (`HardwareCatalog`), implemented in `infra`. A `Repository` is only ever the collection of an aggregate.
- Aggregate roots are marked explicitly. A command may change domain state only through an aggregate root; repositories save and delete only aggregate roots. Architecture checks enforce both boundaries.
- A command acting on an entry of the archive also saves what it did as a journal entry (`JournalEntry`, an aggregate of its own with no entities inside), in its transaction. An entity keeps the moment it was last changed itself: its mutating methods take `now`, which the handler takes from the injected `Clock` ([features/journal.md](features/journal.md)).
- The repository adapter restores always-valid value objects read back from storage with their `restore` factory: they were checked when stored. ArchUnit forbids `restore` outside `infra`.
- Domain services are plain classes; `shared/config/DomainServicesConfig` makes them Spring beans.
- Pure Java: no Spring web, JPA or other infrastructure dependencies.
- Grouped by concept, never by kind of class: an entity, its value objects, its repository interface and its exceptions sit together (`Software`, `SoftwareTitle`, `SoftwareRepository`, `SoftwareNotFoundException`). A growing domain is split by aggregate (`software/domain/release`). Packages such as `exceptions`, `vo`, `entities`, `models`, `services` are forbidden.

### Reads: a plain read model
- Reading never loads domain entities. Entities exist to guard rules on change; a read changes nothing, so it gets a simple **read model**: records shaped for the response, with scalars.
- The read side lives in the domain's `read` package: the read models and the read repository interface (`SoftwareReadRepository`). It is implemented in `infra` and does not depend on `domain`.
- A read model that no single table holds (the author and group catalogs mix owners and their labels) is read with plain SQL through `JdbcClient`: the adapter is `Jdbc{X}ReadRepository`. SQL that several domains share lives in the read side of the domain it is about: `label/read` holds the main name of people and groups (`MainNameSql`) and the catalog letter condition (`LetterFilterSql`); `user/read` holds who added an entry and when (`AdditionSql`, read as an `Addition` by every entry page); `category/read`, `geo/read` and `hardware/read` hold the names of their own in a language (`CategoryTitleSql`, `GeoNameSql`, `HardwareNameSql`), and `geo/read` the locations of people, groups and labels (`LocationsSql`). `shared/read/NameInLanguageSql` is the one rule under them: the name in the `:language` parameter, else the Russian one. A read repository takes the language as its code.
- A query (`GetSoftwareQuery` + `GetSoftwareHandler`) only asks the read repository and throws `NotFoundException` for a missing entity; the controller maps the read model to its DTO.
- Domain entities and their repository serve only commands.

Domain entities, domain services and use case commands/results use value objects, DTOs and JPA entities use scalars — see [value-objects.md](value-objects.md).

### Repositories
- The repository interface is declared in `domain` and speaks domain objects.
- The implementation lives in `infra`: JPA entities, Spring Data repositories and the MapStruct entity ↔ domain mapper.
- JPA entities never leave `infra`.
- A domain repository serves only commands, so it loads an aggregate only to change it: the row of its root is locked (`PESSIMISTIC_WRITE`) until the transaction commits. A second change of the same aggregate waits and then checks its invariants against the committed state; reads go through the read side and never wait. Aggregates carry no versions.
- A repository writes at once: `save` and `delete` flush before they return. Commands change one aggregate at a time, so holding the writes until commit gains nothing, while plain SQL in the same transaction (catalogs, the read side, answers to domain events) would not see them, and a broken constraint would surface at commit instead of at the change that broke it. The transaction still commits or rolls back as a whole.
- Spring Data `Page`/`Pageable` are allowed in domain repository interfaces: an own pagination type would add mapping without adding meaning.
- Naming: domain interface `SoftwareRepository`, Spring Data interface `SpringDataSoftwareRepository`, adapter `JpaSoftwareRepository`.
- A row an aggregate only refers to and must outlive it (a label of a person) is mapped without `REMOVE` and orphan removal: taking it away, or deleting the aggregate, clears its owner column only. A table shared by several kinds of owners (`entity_location`) is mapped by an entity of each owner, sharing a `@MappedSuperclass`, with `@SQLRestriction` on its type column; the rows of labels and locations are converted by shared helpers of their domains, used by every owner's mapper.

Cross-domain configuration lives in `shared/config`.

Use cases and the domain signal failures by throwing business exceptions; one `@RestControllerAdvice` in `shared/web` turns exceptions into REST statuses and `ProblemDetail` bodies. Controllers never catch exceptions — see [error-handling.md](error-handling.md).

### The REST contract (OpenAPI)

The backend serves the OpenAPI document of the site at `/v3/api-docs/site` (springdoc); the frontend is typed from it ([frontend.md](frontend.md#data-loading)). The document must say exactly what the code sends, so:

- Every component of a DTO record is required — Jackson always writes it. A component marked `@Nullable` may be `null`; no other one ever is (`ContractModelConverter`).
- A nested record is named after its enclosing DTO (`SoftwareDetailsDto.AddedDto`), so records of one simple name stay apart.
- A field whose value is one of a fixed set of the domain refers to that set by name: `@Schema(ref = "ReleaseType")`, a list `@ArraySchema(schema = @Schema(ref = "CreditRole"))`, a query parameter `@Parameter(schema = …)`. The set is registered once in `OpenApiConfig.VALUE_SETS`, taken from the code that holds it — the `code()` of a domain enum (`EnumCodes`) or a list of the domain (`SoftwareCreditDraft.ALLOWED_ROLES`) — in the order the domain gives; the frontend takes it from there and never lists it again. Only the discriminator of a variant keeps a literal `@Schema(allowableValues = …)`. A field of several shapes is a sealed interface of records, one per shape, with `@Schema(oneOf, discriminatorProperty, discriminatorMapping)`; never `Object` or `List<?>`. A `@JsonRawValue` string carries its JSON shape in `@Schema`.
- A method answering other than `200` says so: `@ResponseStatus` (`201` for `ResponseEntity.created`, `204`, `202`), `@ApiResponse` for a file or for answers of several statuses. The error answers come from the `@ResponseStatus` of the `ApiExceptionHandler` methods.
- `Actor` and `Language` are resolved from the request and are no parameters of the contract; a `Pageable` is its query parameters.
- `OpenApiContractIT` fails while the document kept in the frontend differs from the served one; `make api-types` writes it and generates the frontend types.
- The public API has a document of its own, apart from this one ([features/public-api.md](features/public-api.md#openapi-document)).

## Shared building blocks

- `shared/domain` — the shared kernel: concepts of the archive used by several domains, such as `Title`, the abstract value object of every title, and `Language`, a language of the site: of its interface, of the letters to users and of the names kept in several languages.
- `shared/domain/error` — the taxonomy of business errors: `BusinessException` and its kinds (`NotFoundException`, `ConflictException`, `RuleViolationException`, `InvalidValueException`, `AuthenticationRequiredException`), mapped as a whole by `ApiExceptionHandler`.
- `shared/domain/ddd` — DDD building blocks: the `@ValueObject` marker and the `DomainEvent` interface of what an aggregate tells happened.
- `shared/web` — `ApiExceptionHandler`, the only exception → REST status mapping. A change that lost to another running at the same time (a deadlock, a lock not acquired) answers `409 conflict.concurrent`. `AccessTokenBearerFilter` signs a request in by its Bearer access token and `ActorArgumentResolver` gives controllers its `Actor` ([features/accounts.md](features/accounts.md)); `LanguageArgumentResolver` gives them the `Language` of the content.
- `shared/config` — `SecurityConfig` (every request passes; access is decided by the use cases), `AuthProperties`, `ClockConfig` (use cases take the time from a `Clock`); `DomainServicesConfig` registers the domain services; `WebConfig` fixes the page JSON contract: `{content: [...], page: {size, number, totalElements, totalPages}}`.

## Mapping

- MapStruct mappers use `componentModel = "spring"`.
- MapStruct runs together with Lombok through `lombok-mapstruct-binding` in the compiler's `annotationProcessorPaths`; without it MapStruct cannot see Lombok accessors and generates empty mappers.

## Persistence

- The schema is owned by Flyway (`src/main/resources/db/migration`), applied on application start.
- Hibernate runs with `ddl-auto: validate`: an entity that does not match the schema stops the application from starting.
- Schema changes are versioned migrations only (`V{n}__…`). Repeatable migrations (`R__…`) are reserved for fixtures — see [testing.md](testing.md#fixtures).
- A migration never deletes business data to make a schema change easier, and never counts on an import to bring it back: a source may be gone tomorrow, and the archive is the reference. A new required column of existing rows is filled from what is known; when nothing known can fill it, the agent writing the migration stops and asks the user what to do before writing it. SQL run by a migration also bypasses the domain events, so files and the search index would keep what the rows lost.
- An applied migration is never edited: every database that applied it stops starting on the checksum mismatch. A migration that must change anyway comes with the checksum update for each of those databases, applied before the new version is deployed.

## Static checks

All run on every build; nothing is suppressed to get a change through.

- **Formatter** — palantir-java-format through Spotless. Every build formats the Java sources before compiling them (`process-sources`), so code is never reviewed or committed unformatted; `make format` (`./mvnw spotless:apply`) does it alone. Unused imports are removed.
- **Compiler** — `-Xlint:all -Werror` (only `processing` is off: annotations without a processor are normal). Any warning fails the build.
- **Error Prone + NullAway** — run inside `javac` (`.mvn/jvm.config` opens the compiler internals they need). Everything in `com.archive.backend` is non-null unless marked `@Nullable` (`org.jspecify.annotations.Nullable`). Generated sources (MapStruct) are excluded.
- **ArchUnit** — `architecture/ArchitectureTest`, part of `./mvnw test`. It enforces:

| Rule | Check |
|---|---|
| Layers: `web → app → domain`, `infra → domain`; `read` is used by `web`, `app` and `infra`; nothing depends on `web` or `infra` | `layers` |
| `read` does not depend on any domain package | `readSideIsFreeOfDomain` |
| Records in `app` end with `Command` or `Query` | `useCaseInputsAreCommandsOrQueries` |
| A query handler uses of the domain only value objects and business exceptions | `queriesUseOnlyTheReadSide` |
| A query handler's `handle` is `@Transactional(readOnly = true)` | `queriesAreReadOnly` |
| A command handler does not use `read` | `commandsDoNotUseTheReadSide` |
| No domain subpackage is named after a kind of class (`exceptions`, `vo`, `entities`, `models`, `services`, …); `shared/domain/error` and `shared/domain/ddd` are the shared exceptions | `domainIsGroupedByConcept` |
| `domain` has no Spring (except `Page`/`Pageable`), Jakarta, Hibernate or Jackson | `domainIsFrameworkFree` |
| `@Entity` classes live in `infra` and end with `Entity` | `jpaEntitiesLiveInInfra` |
| Spring Data repositories live in `infra`, start with `SpringData` and end with `Repository` | `springDataRepositoriesLiveInInfra` |
| `@RestController`s live in `web` and end with `Controller` | `controllersLiveInWeb` |
| `@Service`s in `app` end with `Handler` | `useCasesAreHandlers` |
| Exceptions in `domain`/`app` extend `BusinessException` | `exceptionsAreBusinessExceptions` |
| `@ValueObject`s live in `domain` and are records, enums, abstract shared value objects of the shared kernel, final cases of one, or final classes without public constructors (always-valid, built by their factory) | `valueObjectsAreDomainRecords` |
| `restore` factories of the domain (`HardwareSet`, `Place`, `OwnLabels`) are called only in `infra` | `restoringIsLeftToInfra` |
| No scalar fields (`String`, `UUID`, numbers, booleans) in `domain`/`app` classes except value objects and exceptions | `noScalarsInDomainAndCommands` |

Not checkable by ArchUnit, left to review: controllers and use cases never catch exceptions to build responses; a command returns only what its work produced, never what its command brought or a value it passed on itself.
