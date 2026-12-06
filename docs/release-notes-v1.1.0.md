# Reading List Service v1.1.0

The submission release. The code is the code of v1.0.1; this tag adds the evidence that the
assessment asks for, so that the submitted commit is a single commit holding the application, the
release verification, the performance evidence and the report.

## What is in this release

| File | What it is |
| --- | --- |
| `reading-list-service-1.1.0.jar` | The REST service: Ktor on Netty, SQLite storage, the five endpoints described in `docs/api/openapi.yaml`. |
| `reading-list-client-1.1.0.jar` | The command-line client: `list`, `get`, `add`, `update`, `delete`, with `--json` output and three distinct exit codes. |
| `SHA256SUMS.txt` | The checksums of the two files above. |

Both JARs are self-contained: no extra files are needed beside them, and the only requirement on the
machine is a Java 17 runtime.

## Running it

```bash
# The service listens on 127.0.0.1:8080 and stores its list in ./data/reading-list.db.
java -jar reading-list-service-1.1.0.jar
```

Two environment variables change that, and nothing else has to be configured:

| Variable | Default | Meaning |
| --- | --- | --- |
| `RLS_PORT` | `8080` | Port the service binds on 127.0.0.1. |
| `RLS_DB_PATH` | `./data/reading-list.db` | File the SQLite database is kept in; the parent directory is created when missing. |

```bash
# The client points at http://localhost:8080 unless told otherwise.
java -jar reading-list-client-1.1.0.jar list
java -jar reading-list-client-1.1.0.jar add --title "The Dispossessed" --author "Ursula K. Le Guin" --status TO_READ
java -jar reading-list-client-1.1.0.jar --base-url http://127.0.0.1:9000 --json list
```

The address can also come from `RLS_BASE_URL`, and `--json` makes the output machine readable: with
that flag stdout carries JSON and nothing else.

## Exit codes of the client

| Code | Meaning |
| --- | --- |
| `0` | The command succeeded. |
| `1` | The service answered with something the client could not read. |
| `2` | The service refused the request; its own message is printed. |
| `3` | The service could not be reached at all; the address that was tried is printed. |

## What is new compared with v1.0.1

No behaviour changed. The three documents below are the difference:

- `docs/PROJECT-RECORD.md` — the record now states the review history of each pull request as it
  happened, and describes the measurement Xu Bowen carried out on the two jars.
- `docs/performance.md` — the performance appendix: what was measured, what it showed, what was
  changed as a result, the threats to validity and the commands that reproduce the numbers.
- `docs/REPORT.md` — the final report, exported to PDF for submission, including the design, the
  toolchain decisions with their justification, the results, the team process and a contribution
  statement for each member.

## What was verified before this tag was published

- `./gradlew clean qualityGate` on the tagged commit, the same gate every pull request had to pass:
  compile, unit tests, detekt, ktlint, JaCoCo coverage and the end-to-end suite.
- 57 tests across the four modules: 5 for the shared model, 16 for the service, 17 for the client,
  19 for the end-to-end and contract suites.
- The end-to-end suite runs the two released JARs in separate processes: it drives the five
  commands, checks the three failure exit codes, and restarts the service to show the list survives.
- The contract suite reads `docs/api/openapi.yaml` at run time and asserts the running service
  against it, so the release agrees with the document rather than with a copy of it.

## Limits of this version

- One reading list, no accounts or users.
- No pagination or filtering on the list.
- Ratings are optional; an entry without one prints `-` in the table and `null` in JSON.
- SQLite runs with `synchronous=NORMAL`, which protects the database against a process crash but may
  lose the last committed transaction after a power failure. The trade is explained in
  `docs/performance.md`.
