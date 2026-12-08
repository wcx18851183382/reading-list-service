# v1.1.6

The submission tag. No production code, no test and no report content changed: this release corrects
two factual slips in the documents and moves the tag so that the copy a reader checks out carries the
correction.

## What is in this release

| Asset | What it is |
| --- | --- |
| `reading-list-service-1.1.6.jar` | The service, runnable with `java -jar`, port and database path passed as arguments |
| `reading-list-client-1.1.6.jar` | The command-line client, runnable with `java -jar` |
| `SHA256SUMS.txt` | The SHA-256 of both jars, produced by the release job from the files it built |

The two jars carry the same production code as `v1.1.5` and the same 72 tests.

## What changed since v1.1.5

- `docs/PROJECT-RECORD.md` no longer shows the #42 review row as `In review`: the row states that it
  was merged as `25d58bf` and released as `v1.1.5`, and the release entry now carries the two hashes
  the release job published.
- The report was re-exported from this commit so that its cover, its release links and its
  reproduction block name `v1.1.6`. The chapter on results is unchanged: the gate still runs 72 tests.

## Running it

```text
git clone https://github.com/wcx18851183382/reading-list-service.git
cd reading-list-service
git checkout v1.1.6
./gradlew clean qualityGate
```

The gate builds every module, runs the 72 tests, detekt, ktlint and JaCoCo, and fails if any of them
fails. The two jars above are the artefacts of the same build with `-PreleaseVersion=1.1.6`.

```text
java -jar reading-list-service-1.1.6.jar
java -jar reading-list-client-1.1.6.jar --base-url http://127.0.0.1:8080 list
```

## Limits

- The tag was cut from a Windows machine with JDK 17 and Gradle 8.7; the pipeline runs the same gate
  on Ubuntu.
- `v1.1.5` and the seven tags before it are left where they are. A published tag is not moved, so the
  72-test suite remains reachable under `v1.1.5` with the records as they stood at that commit.
- The performance figures in the report describe `v1.0.0` and `v1.0.1`; the jars here are newer than
  the ones measured.
