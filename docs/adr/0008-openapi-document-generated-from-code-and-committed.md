# 0008. Generate the OpenAPI document from the code and commit it

- Status: Accepted
- Date: 2026-12-25
- Issue: #93

## Context
Clients of the Employee API in `spring-testing` have no description of it, and nobody notices when a change breaks them.
The Spring Boot BOM manages no OpenAPI library. The API is closed by default (ADR 0007), so somebody has to decide who may
read a description.

## Decision
- `spring-testing` adds `org.springdoc:springdoc-openapi-starter-webmvc-ui`, version property `springdoc.version` in the root
  POM. Release 3.3.1 is itself built with the Spring Boot version used here.
- The document is generated from the controllers and served at `/v3/api-docs` and `/v3/api-docs.yaml`.
- A copy is committed as `spring-testing/openapi.yaml`. A test compares it with the served document, so every change of the
  contract is a visible diff in the PR. Keys are sorted and the server URL is relative, which keeps the diff small.
- Errors are declared, not guessed: 400, 401 and 403 once for all operations, 404 and 409 on the methods that return them.
  All refer to one `Problem` schema, which a test compares with real error responses.
- The document describes the bearer token of ADR 0007 and the roles.
- **The document is public.** It holds no secret, and a client needs it to learn how to authenticate. The operations
  themselves stay closed.
- Swagger UI is off. `SWAGGER_UI_ENABLED=true` switches it on for local use; without it, its paths answer 404.

## Alternatives considered
- Write the document first and generate or check the code against it: better when several teams agree on an API up front; here
  it would be a second source to maintain.
- Spring REST Docs: documents only what a test covers, but does not produce an OpenAPI document by itself.
- Let springdoc read the errors from `RestExceptionHandler`: it lists every handler on every operation, e.g. 409 on `GET`.
- Document only for token holders: protects little, and Swagger UI could not load it, because a browser sends no token.
- A tool that classifies changes as breaking: useful once there are real clients; until then a reviewer reads the diff.

## Consequences
- An API change needs one more step: update `openapi.yaml`. The failing test names the command.
- springdoc releases follow Spring Boot releases, so a Boot upgrade may have to wait for one. An upgrade of springdoc can
  change the document without an API change.
- The Swagger UI files are in the jar although nobody can reach them by default.
