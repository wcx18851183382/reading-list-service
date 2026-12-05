# Reading List Service

Team coursework for Software Development Tools (NUIST–SETU Joint Programme, 2026–2027), CA2.

A reading-list service: a Kotlin REST API with a persistence layer, a command-line client that consumes it, and supporting deliverables including automated tests, CI/CD pipelines and versioned releases.

## Team and roles

| Member | GitHub account | Responsibilities |
| --- | --- | --- |
| Wang Chenxu (lead) | `wcx18851183382` | Repository and implementation: server, client, build, pipelines |
| Xu Bowen | `xubowen1234` | API contract (author and reviewer), pull request review, performance data |
| Zhou Ruibo | `Emr123-vs` | Release verification, documentation and board checks |

Actual participation is recorded in the per-member contribution statements in the final report.

## Current status

Work reaches `main` only through reviewed pull requests. Decisions, task assignments and the current state of the tool chain are recorded in `docs/PROJECT-RECORD.md`.

## Build and run

JDK 17 is required. From the repository root:

```bash
./gradlew build              # compile + unit tests + static analysis + coverage reports
./gradlew clean qualityGate  # full quality gate: build, test, static analysis, coverage, end-to-end tests
./gradlew printVersion       # print the current build version
```

Release builds override the version with `-PreleaseVersion=<x.y.z>`; the same version is applied to artifact names and `build-info.properties`.

On Windows use `gradlew.bat` in place of `./gradlew`.

## Dependencies and references

Libraries, documentation and tutorials used during implementation, extended as the work progresses:

- Gradle (build and dependency management)
- Ktor (HTTP server)
- Clikt (CLI argument parsing)
- kotlinx.serialization (serialization)
- SQLite JDBC (persistence)
- JUnit 5 (testing)
- Detekt, ktlint (static analysis)
- JaCoCo (coverage)
- Shadow (fat jar packaging)
- SLF4J (logging facade, bound to nop in the client so that standard output stays clean)
- SnakeYAML (reading `docs/api/openapi.yaml` in the contract tests, so the assertions come from the document)

## AI usage disclosure

AI assistants were used to draft code, scripts and documentation during this project. Every committed change was reviewed and actually executed by its committer. Each member's involvement and AI usage are stated in their own contribution statement.

## Licence

Coursework; not intended for public release.
