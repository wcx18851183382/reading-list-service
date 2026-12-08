# Reading List Service — Team Assignment Report

**Module:** Software Development Tools, NUIST–SETU Joint Programme, 2026–2027  
**Assignment:** CA2 — Team Assignment  
**Repository:** <https://github.com/wcx18851183382/reading-list-service>  
**Measured release:** v1.0.1 (the second of the two releases benchmarked in §4.3)
**Submission tag:** v1.1.6 (the tagged build this report reproduces)

| Member | GitHub account | Main area |
| --- | --- | --- |
| Wang Chenxu | `wcx18851183382` | Integration, build, service, client, pipeline, release, record |
| Xu Bowen | `xubowen1234` | API contract, persistence and client review, performance measurement |
| Zhou Ruibo | `Emr123-vs` | Release checklist, release verification, quality gate configuration |

---

## 1. Introduction and scope

This report describes a small reading-list service built by a three-person team, together with the
toolchain that delivers it. The application itself is deliberately modest: it stores books, records
whether they are to be read, being read or finished, and exposes that list through a REST API and a
command-line client. The assessment is not about the size of the application but about how it is
built, tested, reviewed, released and measured, so this report concentrates on the decisions behind
the tooling and on the evidence that those decisions were carried out.

The deliverable is one repository containing four modules, two executable releases, a continuous
integration pipeline with a quality gate, a project board, a running project record and this report.
The repository is the authoritative copy of all work: code, tests, configuration, documentation and
the performance evidence all live there, and every change to `main` arrived through a reviewed pull
request.

## 2. Design

### 2.1 Why the code is split into four modules

The first decision was how to share one domain model between the service and the client without
coupling them. Four Gradle modules were created:

| Module | Responsibility | Depends on |
| --- | --- | --- |
| `shared` | `Book`, `BookInput`, `BookStatus`, `ErrorResponse` | Kotlin and kotlinx-serialization only |
| `service` | Ktor HTTP layer, validation, SQLite persistence | `shared`, Ktor, sqlite-jdbc |
| `client` | Clikt commands, HTTP access, rendering, exit codes | `shared`, Ktor client, Clikt |
| `integration-tests` | Contract suite and end-to-end suite | `shared`, JUnit, SnakeYAML |

The `shared` module holds only data types and has no framework dependency. This is the cheapest way
to satisfy "share the domain model where sensible": both sides of the socket agree on the same
serializable types, yet neither imports the other's implementation. It also means the model tests
(7 tests) run without any server or client present.

The `integration-tests` module was kept outside the application modules on purpose. It has no access
to internal functions: the end-to-end suite launches the two released JARs in separate operating
system processes and talks to them only through a socket and a command line. A test in `service`
would not catch a wrong `Main-Class` entry or a missing dependency in the fat JAR; a suite that can
only use what a user can use does catch exactly that.

### 2.2 The contract is written before the code

The five operations are specified in `docs/api/openapi.yaml`:

| Operation | Success | Defined failures |
| --- | --- | --- |
| `GET /books` | `200` array of entries | `500` |
| `POST /books` | `201` entry + `Location` header | `400`, `500` |
| `GET /books/{id}` | `200` entry | `400`, `404`, `500` |
| `PUT /books/{id}` | `200` updated entry | `400`, `404`, `500` |
| `DELETE /books/{id}` | `204` no body | `400`, `404`, `500` |

Two rules make the contract enforceable rather than decorative. First, the OpenAPI document is
required at run time by the contract test suite: field limits, the required fields of an entry, the
allowed status values and the error shape are all read out of the YAML and asserted against a running
service, instead of being copied into the tests as constants. Second, the OpenAPI document is
version-controlled in the same repository as the implementation, so a pull request that changes
behaviour without updating the contract fails the build.

`docs/release-verification.md` records one finding from independently re-running the release: the
service genuinely returns a UUID as the identifier, while the example in the run instructions used a
short value. The implementation matched the contract; the example was wrong. That distinction
mattered because the right fix was to the instruction, not to the code.

### 2.3 Persistence

SQLite through JDBC was chosen over an in-memory store and over an external database server:

- the brief asks for a persistence layer appropriate to the problem, and a single-user reading list
  does not justify a server that another machine would have to provision;
- an in-memory store would not survive a restart, and restart persistence is an explicit test;
- SQLite still allows real SQL, real constraints and a real index, so the persistence layer is
  tested rather than simulated.

The table mirrors the contract. The service assigns `id` and `created_at`; the client supplies
`title`, `author`, `status` and an optional `rating`. A secondary index on `(created_at, id)` marks
the two columns the contract treats as the creation identity. It does not serve the list order
itself: the stamp is stored as `Instant.toString()`, which leaves the fraction off when it is zero,
so the text sorts a whole second after the next millisecond, and SQLite's own `julianday()` keeps
milliseconds and cannot separate two stamps closer than that. The order is therefore built in the
query out of the text itself: the part up to the second, then the fraction padded to nine digits,
which compares in true time order. That expression cannot use the index on `(created_at, id)`, so
the list is sorted by SQLite rather than read in index order, which is the honest price for a
personal reading list; a second column holding a fixed-width stamp would be the change to make if
the list ever grew large enough for it to matter.

Persistence is isolated in `BookRepository`, which knows nothing about HTTP. It receives validated
fields and returns domain objects. Validation lives in the routing layer (`Application.kt`), so the
repository tests can drive storage directly and the validation tests can drive rules without a
database. This separation is what makes the 22 service tests fast and independent.

All SQL uses bound parameters, which removes SQL injection as a class of defect for these five
operations. Every connection is opened and closed with `use`, so a failure does not leak a lock.

### 2.4 A single error model

Every failure has the same JSON body: an `error` sentence and a `details` list, one entry per
violated rule. This type lives in `shared`, so the client deserializes it directly and prints the
service's own wording rather than inventing a message. A title of 201 characters therefore produces
`400` with `title must be between 1 and 200 characters`, and that text is asserted by the tests.

### 2.5 The client fails in three distinguishable ways

The client is a Clikt application with five subcommands and two global options, `--base-url` (also
read from `RLS_BASE_URL`) and `--json`. Its failure model is a sealed class, `ClientFailure`, with
three cases:

| Exit | Condition | Why a separate code |
| --- | --- | --- |
| `0` | Success | Normal shell behaviour |
| `1` | The service answered with an unreadable body | A contract or deployment problem |
| `2` | The service rejected the request | The caller can fix the input; the service's message is printed |
| `3` | The service could not be reached | The caller must start the service or change the address |

The mapping lives in one base class, `ApiCommand`, so no subcommand repeats it. `NotReachable`
prints the address that was tried, which is the first thing a user needs when the service is down.
This is the "degrades gracefully" requirement expressed as observable behaviour, and each of the
three codes is exercised by a separate test.

Status values are accepted leniently (`reading`, `to-read`, `To Read` all work) and normalised to the
contract's enum, so the terminal is forgiving while the wire format stays strict.

## 3. Toolchain decisions and their justification

Each decision below is recorded as decision, alternative and reason, rather than as a list of tools.

### 3.1 Ktor rather than Spring Boot

**Decision:** Ktor 2.3.12 with Netty and kotlinx-serialization.
**Alternative:** Spring Boot.
**Reason:** the service is five routes with JSON and no dependency graph worth injecting. Ktor keeps
startup and artefact size small, and its routing DSL makes the contract easy to read in one file.
Spring Boot would add an application context, auto-configuration and a larger JAR for capabilities
this application never uses. The cost is less built-in validation and OpenAPI generation, which we
accepted and replaced with explicit validation plus a contract test suite.

### 3.2 One pinned toolchain

**Decision:** Gradle 8.7 wrapper committed, JDK 17, all dependency versions in
`gradle/libs.versions.toml`.
**Alternative:** relying on the installed Gradle, or `+` / `latest` versions.
**Reason:** the submission rule is that a clean clone builds on a laboratory machine. A committed
wrapper plus a version catalogue is the mechanism that makes that reproducible: the wrapper pins the
build tool itself, and the catalogue gives every dependency exactly one version string, so two
machines resolve the same artefact. Version drift is a build failure that looks like an application
bug, and pinning removes it. `printVersion` derives the artefact version from the tag, so the tag
name, the release title and the file names cannot disagree.

### 3.3 detekt and ktlint, both configured

**Decision:** detekt for semantic findings, ktlint for formatting, both in the gate.
**Alternative:** one linter, or an IDE plug-in only.
**Reason:** they answer different questions. detekt finds complexity, error handling and code smells;
ktlint enforces one layout so reviews are about behaviour rather than whitespace. An IDE plug-in
cannot block a merge, which is the property we needed. Suppressions are declared in
`.detekt-config.yml` rather than being accepted silently, and the configuration is committed so the
same rules run everywhere.

### 3.4 JaCoCo coverage as a build artefact

**Decision:** JaCoCo attached to each module's build, one report per module.
**Alternative:** no coverage, or a coverage badge only.
**Reason:** a report on disk is evidence that can be opened and discussed; a badge is a claim.
Coverage is not treated as a target in itself — it is used to find untested branches, which is why
the integration tests were added after the first service tests. Each module reports on its own code,
so `service` and `client` show what their own tests reached (about 50 per cent of lines each); the
end-to-end suite runs the two shadow JARs as separate processes and is deliberately outside those
numbers, so the figures are not a cross-module total and are not presented as one.

### 3.5 A single quality-gate job instead of several checks

**Decision:** one CI job named `quality-gate` runs `clean qualityGate`, which compiles every module,
runs unit and integration tests, detekt, ktlint and coverage.
**Alternative:** separate jobs for build, test, lint and coverage.
**Reason:** branch protection requires exactly one named check, and one job cannot pass while one of
its sub-steps fails. Splitting the gate across jobs would mean maintaining a list of required checks
that can silently drift out of date. The cost is a longer single job, which we accepted because a
wrong merge is more expensive than two minutes of CI.

### 3.6 Branch protection that cannot be bypassed

**Decision:** on `main`, require a pull request, one approving review, the `quality-gate` check, an
up-to-date branch, and apply the rules to administrators as well; force pushes and deletions are
disabled.
**Alternative:** protecting only against force push, or allowing the owner to bypass.
**Reason:** the brief requires review for every merge. Because an author cannot approve their own
pull request, "one approval" really means "another person read it". Disabling bypass is what stops
the rule from being optional when someone is in a hurry. The protected branch history confirms the
rule was effective: every change reached `main` as a merge commit of a pull request.

### 3.7 Releases exist only because of a tag

**Decision:** the release workflow triggers on `v*` tags, re-runs the quality gate on the tagged
commit, builds two shadow JARs, writes `SHA256SUMS.txt` and publishes a GitHub release whose notes
are generated from the change history.
**Alternative:** uploading artefacts manually, or releasing from a branch.
**Reason:** the tag is the version, and the gate is green on exactly that commit before anything is
published, so the artefact is traceable to reviewed code. Checksums let a reader verify a download
before running it. The release notes come from merged pull requests rather than from a paragraph
typed afterwards, so they cannot describe something the history does not contain. The release
checklist additionally forbids silently moving a tag; a wrong release is fixed by a new patch tag,
not by rewriting the old one.

### 3.8 `synchronous=NORMAL` instead of WAL

**Decision:** SQLite runs with `synchronous=NORMAL` and a 5 second busy timeout; WAL was not
enabled.
**Alternative:** the default `synchronous=FULL`, or WAL mode.
**Reason:** the default waits for an operating-system flush before acknowledging each commit, and
because the service opens a connection per request, every write pays that cost. `NORMAL` stops
waiting for that flush. With the rollback journal this service uses, the price is a small but
non-zero chance that a power loss in the wrong moment damages the database itself, where `FULL`
guarantees that only the last transaction can be lost. For a personal reading list on one machine
that was judged an acceptable trade, and it is written down here rather than passed over. WAL was
measured on the same machine and was slower for this workload (read-by-id roughly doubled, list
calls rose by more than half), so it was rejected rather than assumed to be faster. This is a
decision made from measurement, not from documentation.

### 3.9 Disclosure of assistance

An AI assistant was used during this assignment for drafting and editing documentation, preparing
build and pipeline configuration, reviewing code and test cases, and operating repository commands.
The team reviewed the resulting changes through the same pull request and quality-gate process as
any other change. The libraries and documentation used are cited in the README and in the references
of this report. No generated content is presented as unaided individual authorship.

## 4. Results

### 4.1 What the gate actually runs

The quality gate runs **72 tests**:

| Suite | Tests | What it proves |
| --- | --- | --- |
| `shared` model | 7 | Serialisation and enum behaviour |
| `service` | 22 | Persistence against SQLite and validation rules |
| `client` | 22 | Argument parsing, rendering, error mapping, exit codes |
| contract | 11 | The running service satisfies `docs/api/openapi.yaml` |
| end-to-end | 10 | The shipped JARs work as a user drives them |

The end-to-end suite includes a restart test: an entry is added, the service process is stopped and
started again, and the entry is still there. It also drives all three failure exit codes — a refused
request (2), an address where nothing listens (3) and a service that answers 200 with a body outside
the contract (1) — so the documented behaviour is tested rather than asserted in prose. The contract
suite reads the OpenAPI document at run time, which is why the two suites cannot drift apart
unnoticed.

The same gate runs detekt and ktlint with no unresolved findings, and produces the JaCoCo report. The
release pipeline repeats the gate on the tagged commit, so a release cannot be cut from unverified
code.

### 4.2 Releases assessed

The table lists the two releases this report measures, because they are the pair that differs in
code. `v1.1.0` and `v1.1.1` are the same code rebuilt for the documentation-only change, so
their JARs match the ones below and each release carries its own `SHA256SUMS.txt` generated by the
release job. The later tags do change behaviour. `v1.1.2` ordered `list` by the timestamp value and
made an answer the client cannot parse exit 1 instead of 3. `v1.1.3` replaced that order with one
that also holds below a millisecond, and fixed the measurement script so a JAR sitting in a folder
whose path contains a space starts. `v1.1.4` changes no production code either: it carries the
edge-case tests that take the suite from 60 to 71, the documentation corrections that follow from
them, and the `400` response now declared for a malformed identifier, which the service already
returned. `v1.1.5` applies the review of that release without touching production code: the two
rendering assertions now read the value in the rating column instead of looking for a dash anywhere
in the line, and the contract suite drives an identifier that is not a UUID and requires the `400` the
contract declares. `v1.1.6`, the submission tag, changes documents only: the project record states
that #42 was merged as `25d58bf` and released as `v1.1.5` rather than leaving it in review, and it
carries the two published hashes. The JARs of these tags are therefore newer than the two measured
here, and the performance figures below describe `v1.0.0` and `v1.0.1` rather than the submission
build.

The release, the gate run and the board are one click each: the
[v1.1.6 release page](https://github.com/wcx18851183382/reading-list-service/releases/tag/v1.1.6),
[the release workflow run that publishes it](https://github.com/wcx18851183382/reading-list-service/actions/workflows/release.yml?query=tag%3Av1.1.6),
and [the project board](https://github.com/users/wcx18851183382/projects/3/views/1).

| Release | Service JAR | Client JAR | Checksums | Notes |
| --- | --- | --- | --- | --- |
| v1.0.0 | `reading-list-service-1.0.0.jar` | `reading-list-client-1.0.0.jar` | `SHA256SUMS.txt` | written + generated |
| v1.0.1 | `reading-list-service-1.0.1.jar` | `reading-list-client-1.0.1.jar` | `SHA256SUMS.txt` | generated from history |

v1.0.1 service JAR is 28,621,418 bytes with SHA256
`400d80f323ab6cc3ea7ae9881234ebc67cf2211f4d08648c66fcbdd48da3b1a4`; the client JAR is 18,005,715
bytes with SHA256 `61d2fd09c8ea8723b3d5339d5359b3f498a7829f7a6ea4d98cd732ac9369eb71`. A reader can
reproduce the check with `Get-FileHash -Algorithm SHA256` against `SHA256SUMS.txt`.

### 4.3 Performance evidence and interpretation

Performance was measured on the released JARs, not on a development build, with
`scripts/perf/measure.ps1` and summarised with `scripts/perf/summarise.ps1`. The script starts the
service on a fresh database in `%TEMP%`, performs 50 warm-up reads, then times 300 creates, 300 list
calls and 300 reads by id. Results below are milliseconds; the full method, both tables and the
threats to validity are in `docs/performance.md`.

| Operation | v1.0.0 mean | v1.0.1 mean | v1.0.0 p95 | v1.0.1 p95 |
| --- | ---: | ---: | ---: | ---: |
| create | 4.70 | 4.49 | 5.78 | 5.81 |
| list | 2.24 | 2.28 | 3.02 | 2.91 |
| getById | 1.30 | 1.40 | 1.65 | 1.69 |

**What was measured:** the client-side latency of the three request types, before and after the
persistence change, on the same machine with the same method.

**What it showed:** the write path improved by about 4.5%, which matches the reason for the change —
fewer disk flushes per commit. The read paths moved within noise: list is 0.04 ms slower on the mean
and faster at the tail, and read-by-id is 0.10 ms slower. No read operation was deliberately
optimised. The slowest create fell from 30.30 ms to 28.82 ms.

**What changed as a result:** the change that was measured is the `synchronous=NORMAL` and busy
timeout configuration in `Db.kt`, retained because it helped writes. The alternative WAL
configuration was measured and rejected because it made reads slower. The finding also set an
honest scope: 300 requests per operation on one machine is enough to justify this small change, not
enough to make a general performance claim, and the report does not make one.

An earlier run during development, on the lead's machine, against the same two versions and the same
300 requests per operation, showed the same shape on the mean: `create` was slightly lower on v1.0.1 with reads
unchanged. Its CSVs were not kept either, so those two figures are quoted only as a direction check,
under the same terms as the table in `docs/performance.md`; the table above is the independent run on
Xu Bowen's machine.

### 4.4 Independent release verification

`docs/release-verification.md` records a team member, on a different machine that had not built the
project, downloading the v1.0.0 artefacts, checking the SHA256 sums, starting the service, running
the five commands and confirming the unavailable-service path exits with code 3. This is stronger
evidence than a local build: it tests the artefact a user would actually receive.

## 5. Team process

Work was organised on a GitHub project board with owners and status, and every task moved from Todo
through review to Done. The repository uses short-lived feature branches with descriptive prefixes
(`feat/`, `test/`, `ci/`, `docs/`, `perf/`), and each branch becomes one pull request. Merges are
merge commits, so the first-parent history of `main` reads as a sequence of reviewed units of work
rather than a stream of unrelated commits.

The pull request discussion is part of the deliverable. Review comments asked for evidence rather
than approval alone: the performance change was reviewed against a before/after table, and the
performance appendix was reviewed against the numbers posted on the measurement issue. A reviewer
also re-ran the summarisation script on the two CSV files to check that the reported percentiles
could be reproduced, which is a stronger review than reading the table.

The project record, `docs/PROJECT-RECORD.md`, is kept in the repository and records decisions with
their reasons, task allocation, the state of each tool and the steps taken. It was updated as work
proceeded, and where it was wrong it was corrected in place through a further pull request so that
the record stays consistent with the repository. Task ownership followed the natural split of the
work: the API contract was authored by the member who then reviewed the persistence and client work
that implemented it, release preparation and verification were owned by the third member, and
integration, pipeline and release operation were owned by the integrator.

Two process lessons are worth recording. First, requiring an up-to-date branch and a green gate meant
that a documentation change went through the same scrutiny as a code change, which caught several
inconsistencies between the record, the README and the contract. Second, a measurement is only useful
when another person can repeat it, so the measurement scripts and the summarisation script were
committed rather than left on one machine.

## 6. What the toolchain changed in the way we worked

The most visible change was that "done" stopped meaning "it works on my machine". Because the gate
runs tests, static analysis, formatting and coverage together, a change is not finished until the
pipeline is green, and because releases are cut only from tags that pass the same gate, a release is
not a separate act of packaging but the last step of the same process.

The contract-first approach changed how disagreement was resolved. Instead of arguing about what an
endpoint should return, the team edited `docs/api/openapi.yaml` and let the contract suite enforce
it; the independent verification then found an error in an instruction example rather than in the
service, which is the cheapest kind of defect to fix.

Branch protection changed review from a favour into a normal step. Since an author cannot approve
their own pull request and administrators cannot bypass the rules, every merge needed a second
reader. That cost some waiting time, but it also produced the review comments and re-measurement that
the performance section depends on.

Finally, committing the measurement and summarisation scripts turned performance from an opinion
into a repeatable check. The WAL alternative was not rejected by taste; it was measured and dropped.
That is the clearest example of the toolchain changing a decision rather than merely recording it.

## 7. Contribution statements

**Wang Chenxu (`wcx18851183382`).** I set up the repository and its Gradle skeleton, wrote the
branching and working agreement, implemented the SQLite persistence layer and the five validated
service endpoints, implemented the command-line client with its three failure exit codes, configured
the quality gate and the release pipeline, operated the tagged releases and maintained the project
record. I also prepared the performance change and the measurement scripts, and wrote the performance
appendix from the measurements posted on issue #12.

**Xu Bowen (`xubowen1234`).** I authored the OpenAPI contract in `docs/api/openapi.yaml` and placed it
under version control, and I reviewed the persistence, service, client, integration-test and
documentation pull requests against that contract. I ran the performance measurement myself on both
released JARs using the committed scripts, posted the resulting means and percentiles on issue #12,
and re-ran the summarisation script on my two CSV files to check the reported values.

**Zhou Ruibo (`Emr123-vs`).** I wrote the release checklist for v1.0.0, reviewed the quality gate and
release pipeline configuration, the test suites, the documentation corrections and the performance
work, and performed the independent verification of the published v1.0.0 release on my own machine:
downloading both JARs, verifying their SHA256 sums, starting the service, exercising the five
commands and checking that an unreachable service exits with code 3. I recorded that verification,
including the instruction example that did not match the service, in `docs/release-verification.md`.

## 8. How to reproduce the results

```text
git clone https://github.com/wcx18851183382/reading-list-service.git
cd reading-list-service
git checkout v1.1.6
./gradlew clean qualityGate
./gradlew :service:shadowJar :client:shadowJar -PreleaseVersion=1.1.6
```

The first three lines matter on a fresh Linux machine: `gradlew` is committed with the executable
bit set, and checking out the submission tag is what makes the build the one the report describes
rather than whatever `main` has moved on to.

Run the service and client:

```text
java -jar service/build/libs/reading-list-service-1.1.6.jar
java -jar client/build/libs/reading-list-client-1.1.6.jar list
```

Reproduce the performance measurement with the released JARs:

```text
powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1 -Jar reading-list-service-1.0.0.jar -Port 18081
powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1 -Jar reading-list-service-1.0.1.jar -Port 18082
powershell -ExecutionPolicy Bypass -File scripts/perf/summarise.ps1 perf-18081.csv perf-18082.csv
```

## 9. References

All libraries are version-pinned in `gradle/libs.versions.toml` and cited in the README.

- Kotlin language and standard library — <https://kotlinlang.org/docs/home.html>
- Ktor server and client — <https://ktor.io/docs/>
- kotlinx.serialization — <https://github.com/Kotlin/kotlinx.serialization>
- Clikt command-line parser — <https://ajalt.github.io/clikt/>
- SQLite JDBC driver (Xerial) — <https://github.com/xerial/sqlite-jdbc>
- SQLite documentation, including `synchronous` and journal modes — <https://www.sqlite.org/pragma.html>
- JUnit 5 — <https://junit.org/junit5/docs/current/user-guide/>
- Gradle build tool and wrapper — <https://docs.gradle.org/current/userguide/gradle_wrapper.html>
- Gradle version catalogues — <https://docs.gradle.org/current/userguide/platforms.html>
- detekt static analysis — <https://detekt.dev/>
- ktlint — <https://pinterest.github.io/ktlint/>
- ktlint Gradle plugin — <https://github.com/JLLeitschuh/ktlint-gradle>
- JaCoCo coverage — <https://www.jacoco.org/jacoco/trunk/doc/>
- Shadow JAR plugin — <https://imperceptiblethoughts.com/shadow/>
- SnakeYAML, used to read the OpenAPI contract in tests — <https://bitbucket.org/snakeyaml/snakeyaml>
- Logback and SLF4J — <https://logback.qos.ch/> and <https://www.slf4j.org/>
- GitHub Actions — <https://docs.github.com/actions>
- GitHub branch protection and required reviews — <https://docs.github.com/repositories/configuring-branches-and-merges-in-your-repository/managing-a-branch-protection-rule>
- GitHub Releases and generated release notes — <https://docs.github.com/repositories/releasing-projects-on-github/automatically-generated-release-notes>
- OpenAPI Specification 3.0 — https://spec.openapis.org/oas/v3.0.3
- Git documentation — https://git-scm.com/doc
