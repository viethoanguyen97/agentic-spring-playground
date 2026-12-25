# 0009. Merge agent-fixed Dependabot PRs after a clean agent review

- Status: Accepted; replaces the rule for agent-fixed Dependabot PRs in [0002](0002-agents-implement-and-fix-ci-in-bounded-loops.md)
- Date: 2026-12-25

## Context

ADR 0002 left every Dependabot PR with an agent-authored commit to the owner. PR #122 (Spring Boot 4.2.1)
showed the cost: the bump needed two image tags changed, `upgrade-migrator` changed them, every check
passed and the review had no findings, but the PR still waited with `needs-human`. The owner does not
want to handle Dependabot PRs by hand.

The merge job also ran only after CI. `claude-review` is a required check, so when the review finished
after CI, the merge was refused and nothing tried again.

## Decision

- `dependabot-auto-merge.yml` runs after CI, Security and Agent Review, and merges only when all three
  passed on the PR's head commit.
- A Dependabot PR with an agent's commit is merged too, if its latest agent review has no `blocker` or
  `major` finding. Otherwise, or if there is no readable review, it gets `needs-human` as before.
- PRs from `agent/*` branches are not affected: the owner merges them.
- The merge stays in a script from `master` that runs no PR code. Agents still hold no credential that can
  write (ADR 0004), and `agent-commit-push.sh` still refuses changes to `.github/` and `.claude/`.

## Alternatives considered

- Merge on green checks alone: CI cannot tell a migration from a weakened test. The reviewers look for that.
- Merge only small or non-Java fixes: a size limit says little about risk, and real migrations would wait again.

## Consequences

- Most Dependabot PRs need no human. `needs-human` remains for 3 failed fix attempts, a blocked agent, or a
  serious review finding.
- Code written by one agent and checked by others can reach `master` without a human reading it. Tests, the
  coverage gate, CodeQL and the review are what stands in between; a bad merge has to be reverted.
- A red Security run now stops the automatic merge of every bot PR.
