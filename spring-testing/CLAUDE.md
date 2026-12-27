# spring-testing

Reference module for Spring Boot testing patterns, around an `Employee` REST API
(`EmployeeController` → `EmployeeService`/`EmployeeServiceImpl` → `EmployeeRepository`, H2).

Shows:
- web slice test with `@WebMvcTest`, `MockMvc` and `@MockitoBean` (`EmployeeControllerUnitTest`); the `@RestControllerAdvice` is part of the slice, so error responses are tested here too
- service test with `@SpringJUnitConfig` and `@MockitoBean` (`EmployeeServiceUnitTest`)
- JPA tests on H2 with `@DataJpaTest` / `TestEntityManager` (`EmployeeRepositoryIntegrationTest`, `EmployeeServiceIntegrationTest`)
- full-context test with `@SpringBootTest` + `@AutoConfigureMockMvc` and no mocks, controller → service → repository → H2 (`EmployeeControllerIntegrationTest`); isolated with `deleteAllInBatch()` in `@BeforeEach`, not `@Transactional`, so the request runs outside the test transaction like a real one
- problem-details assertions: send `.accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)`, then check `content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON)`, `$.status`, `$.title` and `$.errors[*]`
- optimistic-lock conflict: `test_that_updateEmployee_returns_409_when_version_is_stale` and `test_that_a_real_race_is_detected_by_the_version_column` (full context, two overlapping transactions), plus the two 409 tests in the slice test (the service mock throws)
- `Pageable` in `@WebMvcTest`: capture the `Pageable` the controller passes on with an `ArgumentCaptor` to check the page-size limit

## The API

`GET /api/employees` (paged), `GET|PUT|DELETE /api/employees/{id}`, `POST /api/employees` (201 with `Location`).
Controllers take and return DTO records from the `dto` package, never the `Employee` entity; the architecture rule
`rest_controllers_do_not_expose_entities` enforces it for `@RestController` classes (GraphQL resolvers are
`@Controller` classes and are exempt).

- **Errors** are RFC 9457 `ProblemDetail`s from `RestExceptionHandler` (extends `ResponseEntityExceptionHandler`):
  400 for invalid fields (property `errors`: list of `field`/`message`) and for an unknown sort property, 404 for an
  unknown id, 409 for a version conflict.
- **Paging:** default size and maximum come from `spring.data.web.pageable.*` in `application.properties`. A larger
  size is clamped to the maximum, not rejected. The response is a `PagedModel` (`content`, `page`). Sorting is
  limited to the whitelist in `EmployeeServiceImpl`; anything else is a 400, not a 500.
- **Optimistic locking:** `Employee` has `@Version`. The client sends `version` in the `PUT` body; the service
  compares it with the loaded entity (409 on mismatch) and `@Version` catches real races (also 409).
- **Transactions:** `@Transactional(readOnly = true)` on reads and `@Transactional` on writes, on the service.
  `spring.jpa.open-in-view=false`, so lazy loading outside the service does not work.

`ContainerImageIntegrationTest` builds the image from the root `Dockerfile`, starts it and checks health, 401 and the
user id. It is the only test here that needs Docker. It needs the runnable jar, so this module's `pom.xml` builds both jars
in `process-classes`, before the tests; do not move them back to `package`.

Runs with `JWT_ISSUER_URI=<issuer> java -jar target/spring-testing-*-exec.jar`. It depends on `spring-boot-starter-webmvc` and
`spring-boot-starter-data-jpa` (H2 at runtime): the test-scoped `*-test` slice artifacts hid the missing runtime
auto-configuration, so the tests passed while the jar could not start.

Pitfall: JPA entities need a protected no-arg constructor; slice tests that read back from the same persistence context will not show it if one is missing.

Pitfall: the root build compiles with `-parameters`, so unnamed `@PathVariable`/`@RequestParam`/`@Argument` bind by parameter name. A module that overrides the compiler configuration must keep `<parameters>true</parameters>`, or they fail at request time with "Name for argument of type ... not specified".

Pitfall: `@PageableDefault` has its own default size (10) and overrides the configured default page size. Use `@SortDefault` for a stable order.

Pitfall: the new version only shows in the response if the change is flushed (`saveAndFlush`); setting `version` on a managed entity does nothing in Hibernate.

Pitfall: `@Valid` is silently ignored without `spring-boot-starter-validation` (no Hibernate Validator on the classpath).

## Security (ADR 0007)

OAuth2 resource server: accepts JWTs, has no login and no users. Rules are in `SecurityConfiguration`.

| Request | Needs |
|---|---|
| `/actuator/health/**` | nothing (probes) |
| `/.well-known/oauth-protected-resource` | nothing (RFC 9728 metadata, published by Spring Security itself) |
| other exposed actuator endpoints | role `MONITORING` |
| `GET` on the OpenAPI document and Swagger UI | nothing (ADR 0008; Swagger UI answers 404 unless switched on) |
| `GET`, `HEAD` on employees | role `EMPLOYEE_READER` |
| `POST`, `PUT`, `DELETE` on employees | role `EMPLOYEE_WRITER` (does not include reading) |
| anything else | refused, also with a valid token: **a new endpoint needs its own line** |

- **Configuration:** `JWT_ISSUER_URI` is required (no default, so the application does not start without it);
  `JWT_AUDIENCE` defaults to `employee-api`. The issuer is contacted on the first token, not at startup.
- **Roles** come from the token claim `roles` (a list of names without `ROLE_`).
- **CSRF** protection is on, but requests with a bearer token are exempt. A write without one fails there first and gets
  401. Do not disable it: CodeQL and SonarCloud then turn red.
- **Errors:** 401 and 403 are problem details too, but come from `ProblemDetailSecurityErrorHandler`: they happen in the
  filter chain, where `RestExceptionHandler` does not see them. An unknown path is 401/403, not 404.
- **Tests:** `EmployeeApiSecurityIntegrationTest` sends real signed tokens; `TestIdentityProvider` serves the public key
  from inside the test JVM and creates the key on each run. Never commit a key. Other tests
  import `MockTokenConfiguration` (a mock JWT with all roles on every request); `@WithMockUser` has no bearer token, so
  it works for reads only. A `@WebMvcTest` must `@Import(SecurityConfiguration.class)`, or it runs with Boot's default rules.
- `src/test/resources/config/application.properties` is read in addition to the main file; the same file without `config/`
  would replace it.
- The `ERROR` dispatch is permitted on purpose: otherwise a 500 would turn into a 401.

## API description (ADR 0008)

springdoc generates the OpenAPI document from the controllers and serves it at `/v3/api-docs` (JSON) and
`/v3/api-docs.yaml`. `openapi.yaml` in this module is the committed copy, and `OpenApiDocumentIntegrationTest` fails when
the two differ.

- **You changed the API on purpose:** run that test, then `cp target/openapi.yaml openapi.yaml` in this module and check the
  diff. A removed or renamed path, field or status code, or a new required request field, breaks clients.
- **New operation:** 400, 401 and 403 are added to every operation by `OpenApiConfiguration`. Declare the success status and other
  errors with `@ApiResponse` on the method. As soon as one is declared, springdoc drops the generated success response, so
  declare that one too, with `useReturnTypeSchema = true`.
- `Pageable` needs `@ParameterObject`, or it is documented as one object parameter instead of `page`, `size` and `sort`.
- The error schema `Problem` is written by hand; `OpenApiErrorSchemaIntegrationTest` compares it with real errors.
- **Swagger UI** is off; `SWAGGER_UI_ENABLED=true` serves it at `/swagger-ui.html`.
- Each springdoc release is built for one Spring Boot version: upgrade them together.

## Observability (ADR 0006)

- **Actuator:** only `health` is exposed over HTTP (Boot default; `management.endpoints.web.exposure.include` is not set).
  Add e.g. `health,prometheus` to scrape metrics. Everything except `health` needs the role `MONITORING`.
- **Build:** `/actuator/info`, when exposed, shows the commit from `git.properties` (ADR 0010, `BuildInfoIntegrationTest`).
- **Probes:** `/actuator/health/liveness` (no database) and `/actuator/health/readiness` (`readinessState,db`).
  `management.endpoint.health.probes.enabled=true` is required: outside Kubernetes Boot does not create the groups.
- **Business metric:** counter `employees.registered` in `EmployeeServiceImpl` (Prometheus `employees_registered_total`;
  a name ending in `.created` would lose its suffix, `_created` is reserved). It counts after `saveAndFlush`, inside the
  transaction, so a later commit failure would still be counted.
- **Logs:** plain by default, JSON with `logging.structured.format.console=ecs`. The trace id is in both.
- **Tracing:** OpenTelemetry starter, sampling 1.0. `management.otlp.metrics.export.enabled=false` because there is no
  backend; otherwise metrics are pushed to localhost every minute.
- Tests: in a `@SpringBootTest` Boot swaps in a no-op tracer and turns metrics export off, so tests need
  `@AutoConfigureMetrics` / `@AutoConfigureTracing` (`spring-boot-micrometer-*-test`, test scope).
  `StructuredLoggingIntegrationTest` resets the logging system first, because Boot keeps the format of the first context
  in the JVM, and uses `@DirtiesContext`.
- Readiness going DOWN is not tested: an in-memory H2 cannot be taken down reliably.

When adding a testing pattern, add it here as an example, named `*UnitTest` or `*IntegrationTest`.
See the root `CLAUDE.md` for where the Spring Boot 4 test annotations live now.
