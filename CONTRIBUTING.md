# Contributing

This is a personal playground for trying out technologies with an agentic workflow. Contributions are welcome
within the limits below.

## Before you change code

Read [`CLAUDE.md`](CLAUDE.md): it holds the build commands, conventions and the definition of done. Each module also
has its own `CLAUDE.md`; read the one of the module you touch.

## How work flows

Work is tracked in GitHub issues and moves through agent stages. See
[`docs/agent-workflow/README.md`](docs/agent-workflow/README.md). Architecture decisions are recorded in
[`docs/adr/`](docs/adr/).

## Outside issues

Welcome, through the issue forms. Agents act only on issues written by the owner, so an outside issue never
triggers an agent by itself. The owner reads it and, if accepted, takes it over or re-files it.

## Outside pull requests

Welcome for small, focused changes. Open an issue first for anything larger. The automated agent review does not
run on pull requests from forks, so the owner reviews them by hand. CI must be green. Agents never merge. Changes
to `.github/` and `.claude/` get extra care (see [`docs/CODEOWNERS`](docs/CODEOWNERS)).

## Security problems

Do not file them as issues. See [`SECURITY.md`](SECURITY.md).
