# 0007. Protect the Employee API as a JWT resource server

- Status: Accepted
- Date: 2026-12-23
- Issue: #91

## Context
Every HTTP endpoint in the repository is open. The Employee API in `spring-testing` reads and writes data, and has
health probes that an orchestrator calls without credentials (ADR 0006). Internal services usually receive a token
that a central identity provider issued. There is no identity provider here, tests must not need one, and no key may
be committed.

## Decision
- `spring-testing` adds `org.springframework.boot:spring-boot-starter-security-oauth2-resource-server` (and its `-test`
  starter in test scope), versioned by the Spring Boot BOM.
- Boot's decoder checks signature, expiry, issuer and audience. `JWT_ISSUER_URI` has no default: a service without a
  configured issuer does not start. `JWT_AUDIENCE` defaults to `employee-api`, so a token meant for another service of
  the same issuer is refused.
- Roles come from the claim `roles`. `EMPLOYEE_READER` reads, `EMPLOYEE_WRITER` writes, neither includes the other.
  `MONITORING` opens actuator endpoints other than `health`, which stays public.
- Closed by default: `SecurityConfiguration` lists what is allowed and ends with `denyAll()`.
  The one public path outside that list is `/.well-known/oauth-protected-resource`: Spring Security answers it with
  RFC 9728 metadata (how to authenticate, no secrets), and the 401 header points to it.
- No session: the only credential is the `Authorization` header, which browsers do not add by themselves. CSRF
  protection stays on anyway. Requests with a bearer token are exempt, so clients do not notice it, and it is already
  there if somebody adds a cookie login. A write without a bearer token fails that check first; it is answered with
  401 like any other request without a token.
- 401 and 403 have the same problem-details body as the other errors of the API.
- Tests send real tokens, signed with a key made at run time and served by a small provider inside the test JVM
  (JDK `HttpServer`, Nimbus JOSE from Spring Security).

## Alternatives considered
- `authenticated()` as the last rule: a new endpoint would be open to every token holder until somebody notices.
- Method security (`@PreAuthorize`): useful for rules on data; for rules on paths, one table in one place is easier to
  review.
- Only mocked tokens in tests: fast, but skips issuer, audience and signature checks, which are the risky part.
- Keycloak in Testcontainers: closer to production, but slow, needs Docker, and tests Keycloak more than this code.
- A shared secret (HMAC): every service that can check a token could also create one.
- CSRF protection off: safe while no cookie authenticates anybody, but easy to forget when that changes, and static
  analysis (CodeQL, SonarCloud) reports it.

## Consequences
- Running the application needs an issuer URL. It starts and answers health probes while the issuer is unreachable;
  requests with a token then fail with 500 until it is back.
- A new endpoint is refused until it gets a line in `SecurityConfiguration`. Unknown paths answer 401/403, not 404.
- An identity provider with another claim layout (Keycloak nests roles) needs a property change, not code.
- Metrics scraping needs a token with the role `MONITORING`.
