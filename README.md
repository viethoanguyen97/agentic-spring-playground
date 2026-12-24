# agentic-spring-playground
[![CI](https://github.com/viethoanguyen97/agentic-spring-playground/actions/workflows/ci.yml/badge.svg)](https://github.com/viethoanguyen97/agentic-spring-playground/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/viethoanguyen97/agentic-spring-playground/branch/master/graph/badge.svg)](https://codecov.io/gh/viethoanguyen97/agentic-spring-playground)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=viethoanguyen97_agentic-spring-playground&metric=alert_status)](https://sonarcloud.io/dashboard?id=viethoanguyen97_agentic-spring-playground)
<!-- versions:start -->
[![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)](pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot)](pom.xml)
[![Spring Framework](https://img.shields.io/badge/Spring%20Framework-7.1.0-6DB33F?logo=spring)](pom.xml)
<!-- versions:end -->

A playground that simulates an enterprise Java application: a multi-module Maven build with Spring,
used to try out and integrate technologies such as Kafka, GraphQL, Elasticsearch and Spring Batch.
Most of the work is done by AI agents that run in GitHub Actions. A human approves the plan and
merges the result.

## How a change is made

```mermaid
flowchart LR
    issue([Issue]) --> plan[Agents triage<br/>and plan]
    plan --> approve{{Owner<br/>approves}}
    approve --> implement[Agent<br/>implements]
    implement --> check[CI and three<br/>reviewer agents]
    check --> merge{{Owner<br/>merges}}
```

To start, open an [issue](https://github.com/viethoanguyen97/agentic-spring-playground/issues/new/choose) from a
template. The [agent workflow guide](docs/agent-workflow/README.md) explains each step, the commands,
and what to do when an agent stops.

### On your own machine

The same flow also runs locally, up to the pull request. Open Claude Code in this repository and type:

```text
/work-issue <describe what you want, or give an issue number>
```

You approve the plan in the chat. See [Run the agent workflow on your machine](docs/agent-workflow/local.md)
for the setup, the steps, and how it differs from the cloud.

## Run it

You need JDK 25, Maven 3.9+ and Docker with Compose. From the repository root:

```bash
mvn clean package -DskipTests && docker compose up --build
```

This builds one image per application and starts them with Kafka, PostgreSQL, Elasticsearch and Kibana.
`docker compose down` stops everything; add `-v` to delete the data too.

| Service | What you get |
|---|---|
| `spring-testing` | Employee REST API, <http://localhost:8080/actuator/health> |
| `spring-graphql` | GraphQL API, <http://localhost:9001/graphiql> |
| `spring-kafka` | Sends its demo messages, then exits |
| `spring-data` | Migrates and validates the PostgreSQL schema, then exits |
| `spring-batch` | Runs the salary job, then exits |
| Kafka, PostgreSQL | `localhost:9092`, `localhost:5432` (user and database `spring_data`, no password) |
| Elasticsearch, Kibana | <http://localhost:9200>, <http://localhost:5601> |

- **Only some of it:** name the services, for example `docker compose up --build spring-graphql`.
- **Only the images:** `mvn clean package -DskipTests && docker compose build`. They are called
  `agentic-spring-playground/<module>`.
- **The employee API needs tokens.** Set `JWT_ISSUER_URI` to your identity provider before you start it. The address
  must be reachable from inside the container. Without it the API is healthy but accepts no token.

**The images** all come from the root [`Dockerfile`](Dockerfile). They hold a JRE and the application, run as user
10001 instead of root, and have no configuration inside: every setting is an environment variable, so the same image
runs anywhere. The Dockerfile packs the jar Maven built rather than compiling in Docker, which keeps builds fast and
uses one toolchain. The base image is pinned by digest and Dependabot updates it.

| Image | Variables |
|---|---|
| `spring-testing` | `JWT_ISSUER_URI` (required), `JWT_AUDIENCE` |
| `spring-kafka` | `KAFKA_BOOTSTRAPADDRESS` |
| `spring-data` | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` |

Any other Spring property works the same way, for example `SERVER_PORT`.

## Find your way

- [CLAUDE.md](CLAUDE.md): modules, build commands, conventions (for humans and agents). Each module has its own.
- [docs/agent-workflow](docs/agent-workflow/README.md): how agents plan, implement, review and fix CI.
- [docs/adr](docs/adr/README.md): architecture decisions and their reasons.
