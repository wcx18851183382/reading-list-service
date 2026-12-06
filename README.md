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

### Running the service and the client

The build produces two self-contained jars, `service/build/libs/reading-list-service-<version>.jar` and `client/build/libs/reading-list-client-<version>.jar`. The same two files are attached to every release. Start the service in one terminal:

```bash
java -jar service/build/libs/reading-list-service-0.1.0-dev.jar
```

It listens on `127.0.0.1:8080` and keeps the list in `./data/reading-list.db`. Both can be changed without rebuilding:

| Variable | Meaning | Default |
| --- | --- | --- |
| `RLS_PORT` | Port the service listens on | `8080` |
| `RLS_DB_PATH` | SQLite file holding the list | `./data/reading-list.db` |

In a second terminal, drive it with the client. Global options come before the subcommand:

```bash
java -jar client/build/libs/reading-list-client-0.1.0-dev.jar --base-url http://127.0.0.1:8080 list
java -jar client/build/libs/reading-list-client-0.1.0-dev.jar --base-url http://127.0.0.1:8080 add --title "Dune" --author "Frank Herbert" --status TO_READ
java -jar client/build/libs/reading-list-client-0.1.0-dev.jar --base-url http://127.0.0.1:8080 get <id>
java -jar client/build/libs/reading-list-client-0.1.0-dev.jar --base-url http://127.0.0.1:8080 update <id> --title "Dune" --author "Frank Herbert" --status FINISHED --rating 5
java -jar client/build/libs/reading-list-client-0.1.0-dev.jar --base-url http://127.0.0.1:8080 delete <id>
```

`add` prints the new entry with its identifier; use that identifier in `get`, `update` and `delete`. `--json` prints the service body unchanged instead of a table. The client exits with `0` on success, `2` when the service rejects the request, `3` when the service cannot be reached, and `1` when the answer cannot be read.

The jars attached to release `v1.0.0` behave the same way; `SHA256SUMS.txt` beside them carries the checksums.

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
