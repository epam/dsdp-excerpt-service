# AGENTS.md

This file provides guidance to agentic coding agents working in this repository.

> Global code style, Javadoc rules, environment-config policy, Git conventions, and prohibited
> operations are loaded from `~/.claude/CLAUDE.md` and `~/Documents/CLAUDE.md`.
> This file covers only what is specific to **excerpt-service**.

## What this service does

Generates excerpts (PDF, DOCX, CSV) asynchronously. The REST API (`/excerpts`) accepts a generation
request, persists an `excerpt_record` row in `IN_PROGRESS` state, and publishes a Kafka event to the
worker that owns the requested template type. The worker renders the file, uploads it to Ceph, and
updates the record status. Clients poll `GET /excerpts/{id}/status` and download via `GET /excerpts/{id}`.

External dependencies:
* **PostgreSQL** — `excerpt_record` (status tracking) and `excerpt_template` (Freemarker templates).
* **Ceph** — four buckets: `request-signature`, `file-excerpt`, `excerpt-signature`, `excerpt-templates`.
* **Kafka** — topics: `generate-excerpt` (pdf), `generate-excerpt-docx`, `generate-excerpt-csv`. Group id: `excerpt-worker`.
* **digital-signature-ops** — signs PDFs when `requiresSystemSignature=true`. DOCX/CSV cannot be signed.

## Module layout

All five modules build into a **single Spring Boot application**. `excerpt-service-api` bootstraps all others.

* **`excerpt-service-api`** — REST controllers, API services, `ExcerptServiceApplication`, `application.yaml`.
* **`excerpt-service-core`** — JPA repositories, Ceph config, audit aspects, shared exceptions/models.
* **`excerpt-worker-pdf`** — Kafka listener + Camunda external-task worker for PDF generation.
* **`excerpt-worker-csv`** — Kafka listener for CSV generation.
* **`excerpt-worker-docx`** — Kafka listener for DOCX generation (Apache POI / XML rewrite).

Each worker: `*WorkerExcerptListener` (Kafka entry) → `*WorkerExcerptService` (orchestration) →
`*WorkerTemplateService` + `*WorkerStorageService` (Ceph) + renderer.

## Build & test commands

```shell
# Full build: compile + tests + repackage + OpenAPI spec → excerpt-service-api/openapi/swagger.yml
mvn package

# Skip tests (faster)
mvn package -DskipTests

# Run all tests (Surefire runs both *Test.java and *IT.java — no Failsafe in this project)
mvn test

# Run tests in a specific module only
mvn test -pl excerpt-service-api
mvn test -pl excerpt-service-core
mvn test -pl excerpt-worker-pdf

# Run a single test class (unit or IT, both work the same way)
mvn test -pl excerpt-service-api -Dtest=ExcerptControllerIT
mvn test -pl excerpt-service-api -Dtest=ExcerptGenerationServiceTest
mvn test -pl excerpt-service-core -Dtest=ExcerptRecordRepositoryFacadeTest

# Run a single test method
mvn test -pl excerpt-service-api -Dtest=ExcerptControllerIT#shouldReturnStatusOk
```

`mvn package` boots a real Spring context (via `spring-boot-maven-plugin:start`) during
`pre-integration-test` to scrape `/v3/api-docs.yaml`. Keep the application context startable.

## Local run

```shell
mvn package
docker-compose up -d            # service + Postgres + Kafka + Ceph mocks
# Swagger:    http://localhost:7001/openapi
# Kafka UI:   http://localhost:3030
# Debug port: localhost:5005
docker rmi excerpt-service-api -f   # required before rebuilding to pick up code changes
```

`application-local.yaml` contains localhost URLs (hardcoded values acceptable in local profiles only).

## Code style

### Java conventions
* **Java 21**, Spring Boot 4.1.x.
* **2-space indentation**, max line length **120 characters**.
* Follow **Google Java Style Guide**.
* Use **Lombok** to reduce boilerplate: `@Slf4j`, `@RequiredArgsConstructor`, `@Data`, `@Builder`.
  Note: `lombok.config` makes `@Value` copyable into constructors — use `@Value` + `@RequiredArgsConstructor`
  for config fields instead of `@Autowired`.
* **Constructor injection** always — never `@Autowired` on fields.
* **Never** use fully-qualified class names inline (e.g. `java.util.List`). Always add an import.

### Imports
* No wildcard imports (`import java.util.*` is forbidden).
* Static imports are allowed for test assertions and constants, not for general code.
* Order: `java.*`, `javax.*`, third-party, then internal `com.epam.*`. Separate groups with blank lines.

### Javadoc
* **Classes and interfaces** — always add a Javadoc describing purpose and responsibilities.
* **Public and package-private methods** — describe what it does, include `@param`, `@return`, `@throws`.
* **Non-obvious fields** — document units, constraints, or edge cases.
* Use `/** */` Javadoc for class/method/field documentation, `//` only for short inline clarifications
  inside method bodies. Never use `//` to describe what a class or method does.

### Naming
* Classes: `PascalCase`; methods/variables: `camelCase`; constants: `UPPER_SNAKE_CASE`; packages: `lowercase`.
* Worker classes follow the pattern `*WorkerExcerpt{Listener|Service|Storage|Template}`.
* Kafka listeners: `*WorkerExcerptListener`; service orchestrators: `*WorkerExcerptService`.

### Error handling
* Throw domain exceptions from `excerpt-service-core/exception/` (`ExcerptProcessingException`,
  `AuditException`) rather than generic `RuntimeException`.
* `ExcerptProcessingException` carries an `ExcerptProcessingStatus` — use the most specific status.
* `ApplicationExceptionHandler` in the API module centralises REST error mapping — add new exception
  types there, not in controllers.
* In Kafka listeners, let the exception propagate so the `KafkaAuditAspect` captures it correctly.
  Do not swallow exceptions inside `@AuditableListener`-annotated methods.

### Configuration / environment values — CRITICAL
* **Never** hardcode defaults for environment-specific values: URLs, bucket names, credentials.
* Use bare `${ENV_VAR}` (no `:default` fallback) in `application.yaml`.
* `@ConfigurationProperties` fields must remain `null` — no Java-level defaults for env-sourced values.
* Exception: `application-local.yaml` and `application-test.yaml` may contain hardcoded localhost values.

## Security

Provided by `ddm-starter-security`. JWT in the `X-Access-Token` header.
Whitelist (no auth): `/openapi`, `/v3/api-docs/**`, `/swagger-ui/**`, `/actuator/**`.

Disable security in unit tests:
```java
@TestPropertySource(properties = {"platform.security.enabled=false"})
```
The `@ControllerTest` meta-annotation already includes this — prefer it over repeating the annotation.

## Testing conventions

### Unit tests (`src/test/java/`, `*Test.java`)
* JUnit 5 + Mockito, no Spring context (or `@WebMvcTest` / `@JsonTest` slices only).
* Disable security via `@TestPropertySource(properties = {"platform.security.enabled=false"})`.
* Do **not** start a full `@SpringBootTest` context for pure unit tests.

### Integration tests (`src/it/java/`, `*IT.java`)
* Source root `src/it/java/` is added by `build-helper-maven-plugin` in the parent POM.
* Resources go in `src/it/resources/` (e.g. `application-test.yaml`).
* **Always extend `BaseIT`** — it provides the full Spring context, embedded Postgres (Zonky),
  embedded Kafka, and `@AfterEach` cleanup of `excerpt_record` + `excerpt_template`. Never
  write a standalone `@SpringBootTest` that touches the database.
* `BaseIT` activates profile `test` (`@ActiveProfiles("test")`); config is in `application-test.yaml`.
* Camunda is configured with `disable-auto-fetching: true` in test resources to avoid polling.

### Coverage exclusions (Sonar)
`model/**`, `config/**`, `util/Header*`, `annotation/**`, `ExcerptServiceApplication` are excluded.
Do not add production logic to these packages — they are intentionally uncovered.

## Audit (aspect-driven — do not bypass)

* REST entry points must be annotated `@AuditableController(action="...")`.
* Kafka listeners must be annotated `@AuditableListener(action="...")`.
* `ControllerAuditAspect` supports `@GetMapping` (UUID first arg) and `@PostMapping` only.
  New non-standard endpoint shapes require updating the aspect.
* Audit events for exceptions are triggered by `@AuditableException` on exception handler methods.

## Worker / API coupling

* `KafkaHelper` selects a topic from `data-platform.kafka.topics.{pdf,docx,csv}` by `templateType`.
  Adding a new excerpt type: add the topic in `application.yaml`, a new worker module, and update
  `UNSIGNED_TYPES` in `ExcerptGenerationService` if that type cannot be signed.
* Template localization resolution order: `<type>-<requestLang>` → `<type>-<defaultLang>` → `<type>`.
  Default language from `${locale.language}` (no fallback default in production; `uk` is acceptable
  only in local/test profiles).

## Camunda external-task ingress (PDF worker only)

* `PdfGenerationWorker` (`excerpt-worker-pdf/.../worker/`), `@ExternalTaskSubscription("file-generation-topic")`.
* Process variables consumed: `fileTemplate`, `fileData`, `fileLanguage` (optional), `rootProcessInstanceId`.
* Process variable produced: `fileId` (UUID).
* Toggle via `external-task-client.enabled`; Helm configures `camunda.bpm.client.*`.
* CSV and DOCX workers do **not** subscribe to Camunda.

## Jackson 3 (tools.jackson)

This project uses **Jackson 3** (`tools.jackson` group). Key differences from Jackson 2:

* Group/package: `tools.jackson.*` everywhere **except** `jackson-annotations`, which stays `com.fasterxml.jackson.core:jackson-annotations` in Maven and `com.fasterxml.jackson.annotation.*` in Java.
* `JsonMapper` is effectively immutable — always build via `JsonMapper.builder().build()` (or `CsvMapper.builder().build()` for CSV). Never `new JsonMapper()`.
* `JavaTimeModule` is gone — Java Time is supported natively. Use `DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS` instead of `SerializationFeature.WRITE_DATES_AS_TIMESTAMPS`.
* `JsonProcessingException` → `JacksonException` (now a `RuntimeException` — no `throws` declaration needed).
* Testcontainers uses a shaded copy (`org.testcontainers.shaded.com.fasterxml.jackson.*`); leave that unchanged.

## Deploy templates

Helm chart in `deploy-templates/`. **Any change to `application.yaml` keys must be mirrored** into:
* `deploy-templates/values.yaml` — keep entries alphabetical, use `config.` prefix for Java keys.
* `deploy-templates/README.md` — same order, no description in the last column.

## Spring Boot 4 config loading

`bootstrap.yaml` is gone. Runtime config is injected via the env var
`SPRING_CONFIG_ADDITIONAL_LOCATION=file:/app/config/config.yaml` set in `deployment.yaml`.
In local/test profiles nothing sets that variable so `application.yaml` + profile overlays are used.

## Feign HTTP client

OkHttp support was removed. HC5 (Apache HttpClient 5) is used instead — it is auto-configured by
`spring.cloud.openfeign.httpclient.hc5.enabled: true` in `application.yaml`. No `OkHttpClient`
bean is needed. Connection pool sizes live in `values.yaml` under `config.spring.cloud.openfeign.httpclient`.
