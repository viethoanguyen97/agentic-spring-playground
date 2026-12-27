# 0010. Version releases with Git tags

- Status: Accepted
- Date: 2026-12-27
- Issue: #99

## Context
Every module has been version `1.0` since the beginning. There are no tags, releases or notes, so nobody can tell which
commit a jar came from. The version was repeated in ten POMs. `master` accepts changes only through pull requests, so a
workflow cannot push a version bump to it.

## Decision
- **The Git tag is the version.** The POM has one property, `revision`, and it always says `0.0.0-SNAPSHOT`: a development build.
  The release build sets the real number with `-Drevision=1.2.3`. Modules inherit it as `${revision}`;
  `org.codehaus.mojo:flatten-maven-plugin` writes the real number into installed POMs.
- **Semantic versioning**, one version for all modules: major for a breaking change, minor for a feature, patch for fixes only.
  Tags are named `v1.2.3`.
- **Releasing:** the owner starts the workflow `release.yml` on `master` with a version number. It refuses a version that is not
  higher than the last one, and a commit on which a check failed or is missing. It builds the runnable jars, then tags the
  commit and creates a GitHub release with the jars, their checksums and generated notes. `dry_run` stops before the tag.
  The job that runs Maven can only read; the job that can write runs no build (same idea as ADR 0004).
- **Every jar names its commit.** `io.github.git-commit-id:git-commit-id-maven-plugin` writes `git.properties` (commit, commit time,
  version, uncommitted changes). Actuator shows the commit at `/actuator/info` when that endpoint is exposed.
- **Commit messages and pull request titles follow [Conventional Commits](https://www.conventionalcommits.org):**
  `<type>(<optional scope>): <summary>`, with the types `feat`, `fix`, `docs`, `test`, `refactor`, `build`, `ci`, `chore`, `style`, and
  `deps` for Dependabot. A breaking change has a `!` before the colon. GitHub builds the notes from the titles of merged pull requests,
  so the title says what changed for a user of the code, and its type helps to choose the next version.

## Alternatives considered
- A version in the POM that a release raises (`maven-release-plugin`, `versions:set`): needs two commits per release on a protected branch.
- `git describe` as the version of every build: each commit gets its own version, but building then needs the tags, which
  CI's shallow checkouts do not have. `git.properties` answers the same question.
- release-please or semantic-release: they choose the version from the commits, but add a bot with write access that has to be kept running.
- A hand-written changelog: forgotten easily, and it says the same as the pull requests.
- Publishing to Maven Central or a container registry: nobody consumes these artifacts yet.

## Consequences
- A jar with version `0.0.0-SNAPSHOT` is never a release; its `git.properties` says what it is.
- Jar names change with the version. After switching versions locally, run `mvn clean`: the `Dockerfile` accepts one runnable jar per module.
- Old releases get no fixes: a fix goes to `master` and into the next release.
- The convention for titles is written down but not enforced by a check.
