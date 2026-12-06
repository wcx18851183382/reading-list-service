# Reading List Service v1.1.1

The tag the submission is made against. The code is the code of v1.0.1 and the jars are the jars of
v1.1.0; what changed is the documentation, so that the single commit named in the report holds the
report, the record and the evidence around it, all agreeing with each other.

## What is in this release

| File | What it is |
| --- | --- |
| `reading-list-service-1.1.1.jar` | The REST service: Ktor on Netty, SQLite storage, the five endpoints described in `docs/api/openapi.yaml`. |
| `reading-list-client-1.1.1.jar` | The command-line client: `list`, `get`, `add`, `update`, `delete`, with `--json` output and three distinct exit codes. |
| `SHA256SUMS.txt` | The checksums of the two files above. |

Both JARs are self-contained: nothing has to be placed beside them, and the only requirement on the
machine is a Java 17 runtime.

## Running it

```bash
# The service listens on 127.0.0.1:8080 and stores its list in ./data/reading-list.db.
java -jar reading-list-service-1.1.1.jar
```

| Variable | Default | Meaning |
| --- | --- | --- |
| `RLS_PORT` | `8080` | Port the service binds on 127.0.0.1. |
| `RLS_DB_PATH` | `./data/reading-list.db` | File the SQLite database is kept in; the parent directory is created when missing. |

```bash
java -jar reading-list-client-1.1.1.jar list
java -jar reading-list-client-1.1.1.jar --base-url http://127.0.0.1:9000 --json list
```

The client exits with `0` on success, `1` when it cannot read the answer, `2` when the service
refuses the request and `3` when the service cannot be reached.

## What is new compared with v1.1.0

Behaviour is unchanged. Three documents moved:

- `docs/REPORT.md` names this tag as the submission tag, so the report and the release point at the
  same commit.
- `README.md` links every library and tutorial it names. The report says the sources are kept in the
  README, and before this tag the README listed the libraries without a single link.
- `docs/PROJECT-RECORD.md` states the merge of the report, the publication of v1.1.0, the closed
  card and the state of the board, and its next steps no longer describe work that had been done.

## What was verified before this tag was published

- `./gradlew clean qualityGate` on the tagged commit: compile, unit tests, detekt, ktlint, JaCoCo
  coverage and the end-to-end suite, the same gate every pull request had to pass.
- The release job runs that gate again on the tagged commit and publishes only when it passes.
- 57 tests across the four modules: 5 shared, 16 service, 17 client, 19 integration (10 contract, 9
  end-to-end).

## Limits of this version

The limits are the ones of v1.1.0, because the code is the same: one reading list and no accounts,
no pagination on `list`, ratings optional, and SQLite running with `synchronous=NORMAL`, which
survives a process crash but may lose the last committed transaction after a power failure. The
trade is explained in `docs/performance.md`.
