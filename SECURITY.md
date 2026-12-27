# Security policy

## Supported versions

This is a playground without release branches. Only the current state of `master` is supported: a fix goes there and into
the next release, never into an old one.

| Version  | Supported |
|----------|-----------|
| `master` | ✅        |
| anything else | ❌   |

## Reporting a vulnerability

Report it privately through GitHub's private vulnerability reporting:
<https://github.com/viethoanguyen97/agentic-spring-playground/security/advisories/new>
(Security tab → "Report a vulnerability").

Do **not** open a public issue, pull request or discussion for a vulnerability.

Please include:

- the affected file, workflow or module,
- steps to reproduce,
- the impact you see.

## What to expect

This is a single-maintainer project, so handling is best effort. You can expect an acknowledgement within about a
week, then either a fix or a reasoned decision not to fix. You are credited in the advisory unless you decline.

## Scope

In scope: the code in this repository and its GitHub Actions and agent workflows, for example an agent job that
holds a write credential, or prompt injection through issue text. The workflow is held to the design in
[`docs/adr/0004-agents-hold-no-credential-that-can-write.md`](docs/adr/0004-agents-hold-no-credential-that-can-write.md).

Vulnerabilities in third-party dependencies belong to those projects. Dependabot keeps the versions here current.
