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

The jars attached to release `v1.1.6` behave the same way; `SHA256SUMS.txt` beside them carries the checksums.

### Performance measurement

`scripts/perf/measure.ps1` starts the service on a fresh temporary database, runs warm-up reads, then times 300 creates, list calls and reads by id; `scripts/perf/summarise.ps1` reads the resulting CSVs and prints the mean, p50, p95, p99 and maximum per operation. The raw CSVs are measurement output and are not committed to the repository.

```powershell
powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1 -Jar reading-list-service-1.0.0.jar -Port 18081
powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1 -Jar reading-list-service-1.0.1.jar -Port 18082
powershell -ExecutionPolicy Bypass -File scripts/perf/summarise.ps1 perf-18081.csv perf-18082.csv
```

## Dependencies and references

Libraries, documentation and tutorials used during implementation, extended as the work progresses. Every entry links to the source that was read while the code was written, so a reader can check the API the code relies on:

- Kotlin language and standard library — https://kotlinlang.org/docs/home.html
- Gradle, the wrapper and version catalogues — https://docs.gradle.org/current/userguide/gradle_wrapper.html and https://docs.gradle.org/current/userguide/platforms.html
- Ktor (HTTP server) — https://ktor.io/docs/
- Clikt (CLI argument parsing) — https://ajalt.github.io/clikt/
- kotlinx.serialization (serialization) — https://github.com/Kotlin/kotlinx.serialization
- SQLite JDBC (persistence) — https://github.com/xerial/sqlite-jdbc
- SQLite pragmas, including `synchronous` and journal modes — https://www.sqlite.org/pragma.html
- JUnit 5 (testing) — https://junit.org/junit5/docs/current/user-guide/
- Detekt (static analysis) — https://detekt.dev/
- ktlint and its Gradle plugin (static analysis) — https://pinterest.github.io/ktlint/ and https://github.com/JLLeitschuh/ktlint-gradle
- JaCoCo (coverage) — https://www.jacoco.org/jacoco/trunk/doc/
- Shadow (fat jar packaging) — https://imperceptiblethoughts.com/shadow/
- SLF4J (logging facade, bound to nop in the client so that standard output stays clean) — https://www.slf4j.org/
- Logback (logging implementation in the service) — https://logback.qos.ch/
- SnakeYAML (reading `docs/api/openapi.yaml` in the contract tests, so the assertions come from the document) — https://bitbucket.org/snakeyaml/snakeyaml
- GitHub Actions, branch protection and generated release notes — https://docs.github.com/actions, https://docs.github.com/repositories/configuring-branches-and-merges-in-your-repository/managing-a-branch-protection-rule and https://docs.github.com/repositories/releasing-projects-on-github/automatically-generated-release-notes

## AI usage disclosure

AI assistants were used to draft code, scripts and documentation during this project. Every committed change was reviewed and actually executed by its committer. Each member's involvement and AI usage are stated in their own contribution statement.

## Licence

Coursework; not intended for public release.
