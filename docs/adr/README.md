# Architecture Decision Records

How and why the repository is built the way it is. For how the agent workflow works day to day, see the
[agent workflow guide](../agent-workflow/README.md). Format and rules: `.claude/skills/adr/SKILL.md`.

| # | Decision | Status |
|---|----------|--------|
| [0001](0001-github-issues-as-agent-control-plane.md) | Use GitHub issues and labels as the control plane for agents | Accepted |
| [0002](0002-agents-implement-and-fix-ci-in-bounded-loops.md) | Let agents implement approved issues and fix red CI, within fixed bounds | Accepted |
| [0003](0003-parallel-reviewers-with-one-advisory-comment.md) | Review every PR with parallel reviewers and one advisory comment | Accepted |
| [0004](0004-agents-hold-no-credential-that-can-write.md) | Agents hold no credential that can write | Accepted |
| [0005](0005-flyway-migrations-and-postgresql-tests-in-spring-data.md) | Version the spring-data schema with Flyway and test it on PostgreSQL | Accepted |
| [0006](0006-observability-with-actuator-micrometer-and-opentelemetry.md) | Add observability with Actuator, Micrometer and OpenTelemetry | Accepted |
| [0007](0007-jwt-resource-server-for-the-employee-api.md) | Protect the Employee API as a JWT resource server | Accepted |
| [0008](0008-openapi-document-generated-from-code-and-committed.md) | Generate the OpenAPI document from the code and commit it | Accepted |
| [0009](0009-merge-agent-fixed-dependabot-prs-after-a-clean-review.md) | Merge agent-fixed Dependabot PRs after a clean agent review | Accepted |
| [0010](0010-version-releases-with-git-tags.md) | Version releases with Git tags | Accepted |
