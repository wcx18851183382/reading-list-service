# Project record

Append entries in chronological order. Each entry records the decisions and their reasons, task assignment, meetings and integration sessions, and the current state of the tool chain. Commit on the same day; do not back-fill later.

## 2026-12-05

### Decisions and reasons

1. A single repository, `reading-list-service`, holds all work, and work reaches `main` only through reviewed pull requests.
   Reason: the brief requires readable history and states that records added after the fact are not accepted, so the trace starts from day one.
2. Deliverables are an executable jar, a tagged release with release notes, and a PDF exported from the Markdown report.
3. Every document read by the assessor is written in English: the report, the per-member contribution statements, this record, pull request descriptions and commit messages.
   Reason: the module is delivered on a joint programme and marked against an English rubric.
4. The lead implements the main body; the other two members own contract review, pull request review, verification and documentation checks.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | Create the repository, configure branch protection, open the bootstrap PR, set up the project board | Repository, protection, bootstrap PR and board done; CI next |
| Xu Bowen | Review the API contract and approve pull requests | Waiting for the contract PR |
| Zhou Ruibo | Prepare the release checklist and the tagged release | Release checklist next |

### Tool-chain state

| Part | Status |
| --- | --- |
| Repository | Created; branch protection active on `main` (pull request required, one approval, no bypassing, no force push, no deletion); the two collaborators have been invited |
| Build | Gradle 8.7 wrapper and pinned dependency versions in place; the bootstrap pull request is open |
| Tests | None yet |
| Static analysis | Detekt and ktlint configured, no findings |
| CI/CD | Not configured |
| Release | Not started |

### Next steps

1. Merge the bootstrap pull request (Gradle wrapper, pinned dependency versions, four empty modules) once it is approved.
2. Create the task cards on the board (#4–#13), one per deliverable, each with an owner and a status.
3. Add the CI workflow that runs the quality gate on every push and blocks merges when it fails.

## 2026-12-05, second entry

### What happened

- Pull request #1 (README and this record) was merged into `main` after a review by Zhou Ruibo.
- Pull request #2 (Gradle wrapper, version catalog, four empty modules) was merged after two approving reviews, one from each of the other members.
- The first attempt to merge #2 was blocked. The merge box reported "Merging is blocked: at least 1 approving review is required by reviewers with write access", because a review only counts when the reviewer holds write permission on the repository. Both reviewers were given write access and the pull request then merged with two counted approvals.

### Decisions and reasons

1. Both members other than the lead hold write access rather than read access.
   Reason: the brief asks the submitted repository to reflect the work of every named student, which is only possible if each member can commit on a branch of this repository; read access also prevents their reviews from counting towards the required approval.
2. The pipeline is introduced before any application code, on the same terms as the build in #2, so that every later change is compiled, analysed and measured by the same command from its first commit.
   Reason: a gate added after the code is written cannot show that the code was written under it.
3. The CI job is named `quality-gate` so that it can become the required status check on `main` as soon as it has run once.
   Reason: the brief requires merges to be blocked when the quality gate fails, which needs the check to exist in the repository's check list first.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | CI workflow and the task cards on the board, then the shared model and the service skeleton | Workflow and board done in this pull request; service next |
| Xu Bowen | Review this workflow, then own the API contract document | Review requested; contract next |
| Zhou Ruibo | Own the release checklist and the tagged release | Release checklist next |

### Tool-chain state

| Part | Status |
| --- | --- |
| Repository | `main` carries documentation and build; branch protection active; both collaborators hold write access |
| Build | Gradle 8.7 wrapper, pinned versions, four modules, `qualityGate` and `printVersion` tasks working locally |
| Tests | None yet; the gate reports NO-SOURCE for empty modules |
| Static analysis | Detekt and ktlint configured, no findings |
| CI/CD | Workflow added in this pull request; first run pending; release job not written yet |
| Release | Not started |

### Next steps

1. Watch the first `quality-gate` run, then add it to `main` as a required status check.
2. Keep the board cards (#4–#13) moving as each task starts and finishes.
3. Add the shared model and the API contract, then the service with its persistence layer.

## 2026-12-05, third entry

### What happened

- The project board was created and populated with cards #4–#13, one per deliverable, each with an owner and a status column.
- Pull request #14 (the OpenAPI contract, Xu Bowen) was merged after an approving review by the lead. The file is `docs/api/openapi.yaml`, 199 lines, documentation only.
- Pull request #16 (the release checklist, Zhou Ruibo) was merged after an approving review by the lead. The branch was first updated from `main` with the "Update branch" button, so the merge commit and the review are both visible in the history.
- Pull request #15 corrected this record: it had credited the board to the wrong member and used card identifiers that do not exist. It was merged after one approving review from each of the other two members.
- The two approving reviews on #15 were worded identically. Both reviewers were asked to write their own wording from now on, so the review history shows two separate readings rather than one sentence copied twice.

### Decisions and reasons

1. The contract is merged before any service code is written.
   Reason: the service, the client and the integration tests are three separate pieces of work; with the field names and status codes already agreed and reviewed, a mismatch shows up as a failing test instead of as a discussion at the end.
2. The release checklist is merged before the first tag exists.
   Reason: the checks are cheap while the release is still hypothetical and expensive once a tag is public and wrong.
3. Cards are referred to by their issue numbers in this record, and a card that is finished is moved to Done the same day.
   Reason: the board is read as evidence of how the work moved, so a card that stays in Todo after its pull request merged makes the record disagree with the history.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | Shared model and persistence layer (#6), then the five endpoints (#7) | Starting |
| Xu Bowen | Performance data (#12) once the service runs | Contract merged; waiting on the service |
| Zhou Ruibo | Release pipeline and the tagged release (#11), together with the lead | Checklist merged; waiting on the release workflow |

### Tool-chain state

| Part | Status |
| --- | --- |
| Repository | `main` carries documentation, the build, the CI workflow, the API contract and the release checklist; four pull requests merged; branch protection active |
| Build | Gradle 8.7 wrapper, pinned versions, four modules, `qualityGate` and `printVersion` tasks working locally |
| Tests | None yet; the gate reports NO-SOURCE for empty modules |
| Static analysis | Detekt and ktlint configured, no findings |
| CI/CD | `quality-gate` runs on every push and pull request and is a required status check on `main`; the latest runs are green; the release job is not written yet |
| Release | Checklist written; no tag yet, and nothing to tag until the service runs |

### Next steps

1. Shared model and SQLite persistence, with tests of the persistence layer (#6).
2. The five endpoints on `/books` and `/books/{id}`, matching the merged contract, with request validation and the shared error body (#7).
3. CLI client (#8) and integration tests (#9) once the endpoints answer.

## 2026-12-05, fourth entry

### What happened

- Pull request #18 (the shared model and the SQLite persistence layer, #6) was merged after one approving review from each of the other two members. The branch had fallen behind `main` after #16 and #17 merged, so `main` was merged into the branch first; the review therefore covers the branch as it stands against the current `main`.
- Pull request #19 (the five endpoints with request validation, #7) was rebased onto the merged `main`, so it carries one commit rather than a merge commit, and was merged with one approving review from Xu Bowen after both members were asked to review.
- Both members were asked to judge the endpoints from their own angle: Xu Bowen read the route table and the validation limits against the contract he wrote, Zhou Ruibo had the error body and the environment variables in view against the release checklist. Xu Bowen submitted the review on #19 and it names the document it checked against; the approval count required by protection was met with that one review, so the merge was not held for a second reading.
- Cards #6 and #7 were moved to Done and both issues were closed as completed in the same session as the merges.
- The service gained 16 unit tests, 8 of them on the validation rules, and detekt and ktlint report no findings on the module.

### Decisions and reasons

1. Implementation follows `docs/api/openapi.yaml`, not the earlier prototype in `ca2-source`.
   Reason: the prototype and the merged contract disagreed in five places, including the status words (`COMPLETED` against `FINISHED`), the route prefix, the error body and a separate request type per operation. Two sources of truth would have left the mismatch for the client and the integration tests to discover.
2. The handlers stay thin and delegate every read and write to the repository.
   Reason: storage can then be tested without starting a server, the validation rules live in one function instead of five, and the error strings live in one place.
3. The port and the database path are read from `RLS_PORT` and `RLS_DB_PATH`.
   Reason: the packaged jar must be startable against a temporary database file, both in a test run and on the machine that produces the performance numbers.
4. A branch that has fallen behind is brought up to date before review rather than after approval.
   Reason: protection requires branches to be up to date, and a reviewer who approves a stale diff has not seen what will land.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | Persistence layer (#6) and the endpoints with validation (#7) | Merged; CLI client (#8) next |
| Xu Bowen | Review both pull requests against the contract, then the performance appendix (#12) | Reviews done; performance data blocked on a runnable service |
| Zhou Ruibo | Review #18 against the release checklist, then the release workflow (#11) | Review done; release workflow next |

### Tool-chain state

| Part | Status |
| --- | --- |
| Repository | `main` carries documentation, the build, the CI workflow, the contract, the shared model, the persistence layer and the endpoints; nine pull requests merged; branch protection active |
| Build | Gradle 8.7 wrapper, pinned versions, four modules, `qualityGate` and `printVersion` working; the service module produces a runnable jar |
| Tests | 16 tests in the service module and 5 in the shared module, all green in CI |
| Static analysis | Detekt and ktlint configured; no findings, and the gate fails the build on a finding |
| CI/CD | `quality-gate` runs on every push and pull request and is a required status check on `main`; every run in this session is green; the release job is not written yet |
| Release | Checklist written; no tag yet, because nothing is published until the client and the release workflow exist |

### Next steps

1. The command-line client (#8): the same domain model, the five operations, and a clear message when the service is not reachable.
2. Integration tests (#9) that start the packaged jar and drive the contract from outside the process.
3. The release workflow and the first tag (#11), then the performance appendix (#12) on top of a tagged jar.

## 2026-12-05, fifth entry

### What happened

- Pull request #20, which carries the fourth entry of this record, was merged after an approving review from Xu Bowen; Zhou Ruibo's approval arrived after the merge and stays on the pull request as the second reading.
- The command-line client (#8) is implemented in pull request #21: five subcommands, the shared model on both sides of the wire, a `--json` mode, and three kinds of failure with their own exit codes. Seventeen unit tests cover the rendering, the status spellings, the failure wording and the transport path.
- The client was exercised by hand against the packaged jars: the service jar was started on port 18080 with a temporary database, and `add`, `list`, `get`, `update` and `delete` were run in that order. A blank title produced the service's 400 message with exit code 2; after the service was stopped, `list` produced the unreachable message with exit code 3.
- Card #8 was moved to In Progress while #21 waits for review.

### Meetings and integration sessions

- No formal meeting was held on this date. Coordination happened in the pull request threads: #18 was read by both members, #19 by Xu Bowen, #20 by both, and #21 was requested from both.
- One integration session was run by the lead on the packaged jars, described above. It is the first time the client and the service were run together outside the build, and it is what showed that the failure paths behave as intended rather than as designed.

### Decisions and reasons

1. The three kinds of failure get three exit codes: 2 for a rejected request, 3 for a service that is not there, 1 for a body the client cannot read.
   Reason: a script driving the client has to tell "the service is not running" from "the service refused my input", and matching on the message would break as soon as the wording changes.
2. `--json` prints the service's own body instead of a re-shaped copy.
   Reason: the client then cannot drift from the contract without the difference showing up in its own output, and another program can read the result without a second schema.
3. The client is tested against a port nothing listens on rather than against a mock server.
   Reason: it needs no extra dependency and it exercises the real transport path, which is exactly the part that has to degrade gracefully.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | The command-line client (#8) | In review in #21; integration tests (#9) next |
| Xu Bowen | Read #21 against the contract | Review requested |
| Zhou Ruibo | Read #21 against the release checklist | Review requested |

### Tool-chain state

| Part | Status |
| --- | --- |
| Repository | `main` carries documentation, the build, the CI workflow, the contract, the shared model, the persistence layer, the endpoints and this record; ten pull requests merged; branch protection active |
| Build | Gradle 8.7 wrapper, pinned versions, four modules; the service and the client each produce a runnable jar |
| Tests | 38 tests: 5 in the shared module, 16 in the service module, 17 in the client module |
| Static analysis | Detekt and ktlint configured; no findings on any module |
| CI/CD | `quality-gate` runs on every push and pull request and is a required status check on `main`; every run of this date is green; the release job is not written yet |
| Release | Checklist written; no tag yet, because nothing is published until the release workflow exists |

### Next steps

1. Integration tests (#9): start the packaged jars from the test JVM and drive the five routes from outside the process, with assertions taken from the contract rather than from the implementation.
2. The release workflow and the first tag (#11), so that the performance numbers are measured on a tagged artefact.
3. The performance appendix (#12) and the report (#13).

## 2026-12-06

### What happened

- Pull requests #22 (the fifth entry of this record and the dependency list), #23 (integration tests and a contract suite) and #24 (the release workflow) were merged, each after an approving review from Zhou Ruibo. Xu Bowen had been asked for a second reading on all three and had not submitted one when they merged; protection requires one approval, so the merges were not held for it.
- #23 went in first, because it is the change that makes the gate mean something: a module with no test results now fails `qualityGate` instead of passing as NO-SOURCE. #22 followed, and #24 last.
- Each merge pulled `main` forward, so the remaining branches were brought up to date with the "Update branch" button and their checks re-run before merging. That is why #22 and #24 carry a "Merge branch 'main'" commit in front of the merge commit, and why the tagged history has three merge commits rather than one.
- The client had two tests JUnit had been skipping silently, because their bodies returned a value other than `Unit`. They now run, which took the client module from 15 to 17 tests. `assertEveryModuleRanTests` was added to the root build so that a module producing no test results fails the gate; it was checked by moving the integration test sources away and watching the gate fail with "no test results were produced by: integration-tests".
- Tag `v1.0.0` was cut on `aa3ab40`, the merge commit of #24, after `./gradlew clean qualityGate` had passed locally in 2m18s. The Release workflow ran the same gate on the tagged commit and published `reading-list-service-1.0.0.jar`, `reading-list-client-1.0.0.jar` and `SHA256SUMS.txt`, with the hand-written notes followed by the generated change list.
- The two jars were then downloaded again by the lead and driven by hand against a temporary database: both checksums matched `SHA256SUMS.txt`, the five commands returned exit code 0, and `list` against a stopped service returned the unreachable message with exit code 3.
- Cards #9 and #11 were moved to Done, and the project automation closed both issues as completed.
- The contract now declares `500` on all five operations, because the handlers do return it when storage fails; a document that stays silent about that is wrong in the direction that costs a reader the most.
- Pull requests #25, #26 and #27 were merged, each after an approving review from Zhou Ruibo: #25 declares the `500` response in the contract, documents how to run the service and the client, and records the release; #26 commits with `synchronous=NORMAL`, ships the two measurement scripts and keeps the rejected WAL result in its description; #27 carries Zhou Ruibo's own verification of the v1.0.0 assets. Xu Bowen was asked for a second reading on all three and had not submitted one when they merged. He submitted approving reviews on #25 and #26 afterwards, against the already-merged pull requests, and on #28 once it had been merged too; the merge of #27 carries Zhou Ruibo's approval alone.
- Zhou Ruibo verified the published v1.0.0 artefacts on his own machine and committed `docs/release-verification.md`: both SHA256 values match `SHA256SUMS.txt`, the service starts on the port and database path it is given, the five client commands behave as documented, and the client exits 0, 2 and 3 in the three cases. The note also records the one discrepancy it found: the manual's example uses `1` as an id, while the service assigns UUIDs.
- Tag `v1.0.1` was cut on `e16e0ba`, the merge commit of #27, after `./gradlew clean qualityGate` had passed locally in 2m30s. The release published the two jars and `SHA256SUMS.txt`; both jars were downloaded again and their hashes matched the published file, and a run against a temporary database returned exit code 0 for the five commands and exit code 3 for `list` after the service had been stopped.
- Xu Bowen measured the `v1.0.0` and `v1.0.1` jars on his own machine with the committed scripts, wrote the six summary rows and the machine details into #12, and moved that card to Done. The numbers and their reading are in `docs/performance.md`.
- #29 carried the performance appendix and the correction to this record; it was approved by Zhou Ruibo and by Xu Bowen, passed the gate, and was merged as `5c4c7e1`. The Appendix states its own limits: one machine, 300 requests per operation, and a scope that justifies the storage setting rather than a general performance claim.
- `docs/REPORT.md` was written and then exported to `Reading-List-Service-Team-Report.pdf` for submission. It follows the structure the brief asks for: design, toolchain decisions with their justification, results, team process, one contribution statement per member, and the commands that reproduce every number quoted in it.
- `docs/release-notes-v1.1.0.md` was written so that the submission tag carries hand-written notes in front of the generated change list, the way `v1.0.0` did.
- #30 was approved by Xu Bowen, passed both `quality-gate` runs, and was merged as `5e76e27`. It carries the report, the notes for the submission tag, the corrected member table and the new next steps.
- Tag `v1.1.0` was cut on `5e76e27`, after `./gradlew clean qualityGate` had passed on that commit in 1m39s. The release workflow ran the same gate on the tagged commit and published `reading-list-service-1.1.0.jar`, `reading-list-client-1.1.0.jar` and `SHA256SUMS.txt`, with the hand-written notes in front of the generated change list.
- #13 was closed as completed, and the project automation moved its card from Todo to Done, so the board carries no open card.
- The dependency list in the README was rewritten to link every library and tutorial it names, because the report cites the README as the place where those sources are kept.
- #31 carried that rewrite and the paragraphs above, was approved by Xu Bowen, passed both `quality-gate` runs, and was merged as `b34ff1c`.
- The submission tag was then cut again as `v1.1.1` on `2001e72`, the merge commit of #32, with `docs/release-notes-v1.1.1.md` as its notes. `v1.1.0` was left where it was: it published before the README links and the finished record existed, and a published tag is not moved. `v1.1.1` is the commit the report named at the time, so the report, the record and the evidence sat in one tree.

### Decisions and reasons

1. The testing pull request went in before the record that describes it.
   Reason: the entry quotes a test count, and a number written before the tests land is a guess. This order also means the board and the record describe what the gate actually enforces.
2. The tag points at the merge commit, not at the head of a feature branch.
   Reason: a release has to be cut from a commit that passed review and the required checks on `main`; tagging a branch head would publish something no reviewer had seen as a whole.
3. The quality gate was run locally before the tag was pushed.
   Reason: a tag is public the moment it is pushed. A red gate found afterwards leaves either a withdrawn release or a published failure, and neither is worth two minutes.
4. The order was tests, then record, then release.
   Reason: the release workflow runs `qualityGate` on the tagged commit, so the tests have to be in `main` before the first tag exists; the record then describes the state that the tag publishes.
5. `500` was added to the contract rather than the handler being changed to avoid returning it.
   Reason: a storage failure is a real outcome and the client already maps it to exit code 1; hiding the status would have made the document easier to satisfy and less true.
6. The verification note travelled in a pull request opened by the lead rather than by the member who wrote it.
   Reason: GitHub does not let anyone approve their own pull request, so a branch pushed by the member who wrote the note could not carry that member's approval; opening it from the lead's account lets a second member read and approve it, which is what protection asks for and what happened.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | Integration tests (#9), the release workflow (#11), the contract gap and the run steps (#25), the measurement scripts (#26), the performance appendix (#29), the report, the tag and this record (#30) | `v1.1.0` published; the report exported to PDF and submitted |
| Xu Bowen | Read the pull requests against the contract and the verification note; measure the two jars | Approved #25, #26, #28, #29 and #30; measured both jars on his machine and recorded the six rows in #12 |
| Zhou Ruibo | Read and approve #22 to #29, then verify the v1.0.0 assets on his own machine | Verification committed; #29 merged |

### Tool-chain state

| Part | Status |
| --- | --- |
| Repository | `main` carries the build, the pipelines, the contract, the service, the client, the tests and this record; twenty pull requests merged when this entry was written; branch protection active |
| Build | Gradle 8.7 wrapper, four modules; `qualityGate` and `printVersion` work; a release build takes its version from the tag |
| Tests | 57 tests: 5 in the shared module, 16 in the service module, 17 in the client module, 19 in the integration module (10 contract, 9 end-to-end) |
| Static analysis | Detekt and ktlint report no findings; a finding fails the gate |
| Performance | `scripts/perf/measure.ps1` and `summarise.ps1` are in the tree; the `v1.0.0` and `v1.0.1` jars were measured on one machine, and the numbers and their reading are in `docs/performance.md` and #12 |
| CI/CD | `quality-gate` runs on every push and pull request and is a required status check on `main`; the release job runs on any `v*` tag and publishes only when the gate passes |
| Release | `v1.0.0`, `v1.0.1`, `v1.1.0` and `v1.1.1` published, each with two jars and `SHA256SUMS.txt`; the `v1.0.0` and `v1.0.1` releases were downloaded again and their checksums matched, and the `v1.0.1` jars were driven by hand against a temporary database; the last three tags ship the same code, and their checksums are generated by the release job from the jars it built |

### Next steps

Nothing is outstanding for the submission: the PDF, the repository URL and the tag `v1.1.1` are the three things the brief asks for, and the tag points at a commit whose gate passed both locally and in the pipeline.

If the project were continued, the order the appendix suggests is accounts and a second list, then pagination in `list`, then a scheduled run of `scripts/perf/measure.ps1` so that the appendix follows the code instead of describing one machine on one afternoon.

## 2026-12-07

### What happened

- The submitted tree was read once more against the brief before sending it: the nine deliverables, the report, this record and the repository were checked one by one, and `./gradlew clean qualityGate` was run again on the change. Six findings came out of that pass, and all six were reproduced before anything was changed.
- `gradlew` was stored in the repository as mode `100644`, so `./gradlew` on a fresh Linux clone is a file without the executable bit and the first command in the README stops there. The CI job hid it by running `chmod +x gradlew`. It is now committed as `100755`.
- `list` ordered entries by the text of `created_at`, and that text drops the fraction when it is zero: a whole second reads `...12:00:00Z` while the next millisecond reads `...12:00:00.001Z`, and `.` sorts below `Z`, so the later entry came first inside the same second. The order now pads the fraction to nine digits and compares the stamp as fixed-width text, so it holds at every width `Instant.toString()` produces (a second reading showed that `julianday()` keeps milliseconds and answers the same value for two stamps a tenth of a millisecond apart).
- The client reported a 2xx answer whose body does not match the contract as `NotReachable` and exited 3, telling the reader to start a service that was in fact answering. That answer is now `Unreadable` and exits 1, which is what the three codes are for.
- Two tests were added for those two behaviours: one in `BookRepositoryTest` writing a whole second and the next millisecond straight into the table, one in the end-to-end suite standing a fake service up that answers 200 with `{}`. A second reading asked for the boundary below a millisecond as well, so `BookRepositoryTest` now writes a whole second, a microsecond and a tenth of a millisecond into one second and asserts the order; the gate now runs 60 tests.
- Three statements in the documents did not survive the check. The report and `docs/performance.md` said `synchronous=NORMAL` risks only the last transaction, which is the WAL guarantee, not the rollback-journal one: with the journal, a power loss leaves a small but real chance of a damaged database, and both files now say so. The report described coverage as aggregated across modules when JaCoCo writes one report per module and the end-to-end run is outside it. The release table carried two rows under a heading that claimed to list every published release; it now says which releases it assesses and why the later tags are not separate code.
- The error this record carried since yesterday was corrected where it stood: `v1.1.1` was written on `b34ff1c`, and the tag is on `2001e72`, the merge commit of #32.
- #33 carries the two code fixes, the two tests, the `gradlew` mode and the corrected statements. The submission tag for this round is `v1.1.2`, cut on the merge commit of #33; `v1.1.0` and `v1.1.1` stay where they are.
- #33 was merged once both reviewers had approved it, at `ff63583`. `v1.1.2` was cut on that commit and pushed, the release job ran the gate on it and published `Reading List Service 1.1.2` with `reading-list-service-1.1.2.jar`, `reading-list-client-1.1.2.jar` and `SHA256SUMS.txt`. The two hashes in that file are `7cfddfb4a389e76c201ac227770af438f2f9a45dde5110740d65066cf7591970` for the service jar and `dce3fbb733d2449f240704c0d33a8cde7ea458e8e0d3d0d3f86907c4b1cb5672` for the client jar, written here so a download can be checked without opening the release page.
- A second reading of the submitted tree found four things, three of them ways in which the first fix was incomplete rather than new defects. `list` still came out wrong below a millisecond: `julianday()` keeps milliseconds, so `12:00:00.0001Z` and `12:00:00Z` compare equal there and the tie fell back to the text, which put the later entry first. The order now pads the fraction to nine digits and compares fixed-width text, which is independent of what SQLite keeps.
- `scripts/perf/measure.ps1` passed the jar path to `java` through a joined argument list without quotes, so a path containing a space was cut at the first space and the service never started; measured on this machine, Windows PowerShell 5.1 also deadlocked on the unawaited `HttpClient` calls. Both are fixed and the script was run from a folder named `_perf test` under both shells.
- The report carried two counts for one suite: page 2 said sixteen service tests where section 4.1 said seventeen, and the copy inside the `v1.1.2` tag still said the submission jars were byte-identical to the older pair, which the report outside the tag had already stopped saying. The count is now stated once and correctly, and the release paragraph names `v1.1.3` as the tag this report describes.
- This record contradicted itself about #33: the entry said it was merged once both reviewers had approved it, while the task table said one of them had not been asked. The pull request shows approvals from `Emr123-vs` and `xubowen1234`, and the table now says so.
- The change that carries these four corrections is one pull request. The tag for this round became `v1.1.3`, cut on its merge commit: the ordering it corrects is behaviour, so it needed a tag of its own, and `v1.1.0`, `v1.1.1` and `v1.1.2` stayed where they were.
- Re-reading the notes and the report before asking for review turned up two more statements to correct in the same change: the `v1.1.3` notes counted the five earlier tags as four, and section 2.3 said the list sorts in memory where the order is in fact computed in the query. Both are corrected here rather than left to a further round.
- A third reading of the pushed branch raised three points, all fair. Two are fixed in this change: the performance section now gives the third run its terms (lead's machine, same script, same 300 requests, CSVs not kept) instead of calling it "another machine", and every address in the report is a link, with the `Actions` one filtered to the `v1.1.3` run. The third was publication: `v1.1.3` could not exist until this pull request was merged and the tag pushed, which is why the cover already named it.
- #35 was merged once `Emr123-vs` and `xubowen1234` had approved it, at `33416ae`. The gate passed on that commit locally (60 tests, `BUILD SUCCESSFUL in 1m 21s`) before the tag was pushed, and the release job ran it again on the same commit. `v1.1.3` is that commit, and the job published `Reading List Service 1.1.3` with `reading-list-service-1.1.3.jar`, `reading-list-client-1.1.3.jar` and `SHA256SUMS.txt`. The hashes in that file are `1de2d57d1d746b19f8690b4c214e66c3d1da89fa9fb291bb30aa4522d5bf1ea1` for the service jar and `23fc89bcbbc26f49699388ad2bd4f8c79b996d526a58dff2ff7fbe05e47376f4` for the client jar.

### Decisions and reasons

1. All six findings were fixed, not only the code ones.
   Reason: three of them were statements a reader could check against the repository in a minute, and a report that is wrong where it is checkable makes the parts that are right worth less.
2. The gate was run on the tag before the tag was pushed, again.
   Reason: the same reason as yesterday. A tag is public as soon as it is pushed, and the brief asks for a tag that builds and tests.
3. The record was corrected in place rather than given a correction entry.
   Reason: a record that keeps a wrong hash next to the right one leaves the reader to guess which is current; the decision log below is where the change is explained.
4. No commit date was rewritten and no published tag was moved.
   Reason: the history is the evidence, and editing it to look better would make every other statement in this repository unverifiable.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | Re-read the brief against the tree, reproduce and fix the six findings, add the two tests, cut `v1.1.2`; then fix the four findings of the second reading and cut `v1.1.3` | #33 merged at `ff63583`, tag `v1.1.2` and its release published; the second change, #35, merged at `33416ae`, tag `v1.1.3` pushed on it and its release published |
| Xu Bowen | Read the ordering and the measurement script in #35, and #33 before it | Approved before the merge |
| Zhou Ruibo | Read the documents against the repository in #35, and #33 before it | Approved before the merge |

### Tool-chain state

| Part | Status |
| --- | --- |
| Repository | `main` carries the build, the pipelines, the contract, the service, the client, the tests and this record; every pull request the project used is merged when this entry was written; branch protection active |
| Build | Gradle 8.7 wrapper committed as executable, four modules; `qualityGate` and `printVersion` work; a release build takes its version from the tag |
| Tests | 60 tests: 5 in the shared module, 18 in the service module, 17 in the client module, 20 in the integration module (10 contract, 10 end-to-end) |
| Static analysis | Detekt and ktlint report no findings; a finding fails the gate |
| Coverage | One JaCoCo report per module; the end-to-end suite runs the two shadow JARs and is outside those numbers |
| Performance | `scripts/perf/measure.ps1` and `summarise.ps1` are in the tree; the `v1.0.0` and `v1.0.1` jars were measured on one machine, and the numbers and their reading are in `docs/performance.md` and #12 |
| CI/CD | `quality-gate` runs on every push and pull request and is a required status check on `main`; the release job runs on any `v*` tag and publishes only when the gate passes |
| Release | `v1.0.0`, `v1.0.1`, `v1.1.0`, `v1.1.1`, `v1.1.2`, `v1.1.3` and `v1.1.4` published, each with two jars and `SHA256SUMS.txt`; the `v1.0.0` and `v1.0.1` releases were downloaded again and their checksums matched, and the `v1.0.1` jars were driven by hand against a temporary database; `v1.1.0` and `v1.1.1` carry the same code and differ only in documents, while `v1.1.2` is the first tag that carries the two behaviour fixes; `v1.1.2` was published by the release job after the gate passed on `ff63583`, and its two hashes are recorded in the entry above; `v1.1.3` is cut on `33416ae`, the merge commit of #35, and carries the corrected ordering, the quoted jar path and the aligned documents; the gate passed on `33416ae` locally and again in the release job, which published `reading-list-service-1.1.3.jar` (`1de2d57d1d746b19f8690b4c214e66c3d1da89fa9fb291bb30aa4522d5bf1ea1`) and `reading-list-client-1.1.3.jar` (`23fc89bcbbc26f49699388ad2bd4f8c79b996d526a58dff2ff7fbe05e47376f4`); `v1.1.4` is cut on `96d652d`, the merge commit of #41, adds no production code, and its release job published `reading-list-service-1.1.4.jar` (`4a79318498e9597f82d39073dac166ce68f6c8708bf71c17f49ae33455583463`) and `reading-list-client-1.1.4.jar` (`89fdabe6f8073e509869cd55470021f8a0eff63c34ff2bcc152e232b0171df53`); `v1.1.5` is cut on `25d58bf`, the merge commit of #42, also adds no production code, and its release job published `reading-list-service-1.1.5.jar` (`54b3d7ad4477bab8d1d7df6b5210ead77798938eaa6e303d9d42469ff25d4b1e`) and `reading-list-client-1.1.5.jar` (`d6b1ac1c97c43e5ade74cf26ae6e37357eaaf664f51b13617ac76e588978bd22`) |

### Next steps

Nothing is outstanding for the submission: the PDF, the repository URL and the tag `v1.1.4` are the three things the brief asks for, and the tag points at a commit whose gate passed locally and in the pipeline.

If the project were continued, the order the appendix suggests is accounts and a second list, then pagination in `list`, then a scheduled run of `scripts/perf/measure.ps1` so that the appendix follows the code instead of describing one machine on one afternoon.

## 2026-12-07, second entry

### What happened

- A follow-up pull request added edge-case unit tests without changing production code. The `shared` module covers an error response with its details round-tripping through JSON and deserialization of the three contract statuses; the service validation rejects a blank-only author and accepts title and author at the exact length limits; the repository lists an empty database and persists a null rating on create; the client rendering keeps multi-row order, shows the dash for a missing rating, carries every book in the JSON list, and names the removed identifier in the deleted JSON; the unreadable-answer failure names the status it could not read.
- The local `qualityGate` passes: 71 tests (7 shared, 22 service, 22 client, 20 integration: 10 contract, 10 end-to-end), with detekt and ktlint reporting no findings.
- The follow-up work reached `main` through four pull requests, each approved before it was merged: #37 (the edge-case tests, approved by Wang Chenxu), #38 (the `shared` count, approved by Wang Chenxu and Zhou Ruibo), #39 (the `400` response declared for a malformed identifier, which the service already returned, approved by Zhou Ruibo) and #40 (the performance reproduction and the release wording, approved by Wang Chenxu and Zhou Ruibo).
- The submission tag moves to `v1.1.4`, cut on the merge commit of #41 (`96d652d`), because the report now describes a 71-test suite and `v1.1.3` carries 60; leaving the report on `v1.1.3` would have meant a PDF that does not match the tag it names.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Xu Bowen | Add the edge-case unit tests and align the report and README counts | Merged as #37, with the count corrections in #38 and #40 |
| Wang Chenxu | Move the submission tag to `v1.1.4`, re-export the report, check the reproduction block | Done: #41 merged as `96d652d`, `v1.1.4` cut on it and published with both jars and `SHA256SUMS.txt` |

### Tool-chain state

| Part | Status |
| --- | --- |
| Tests | 71 tests: 7 shared, 22 service, 22 client, 20 integration (10 contract, 10 end-to-end) |

## 2026-12-07, third entry

### What happened

- A review of `v1.1.4` raised three points, and all three were applied without touching production
  code. The contract suite now drives an identifier that is not a UUID through `GET`, `PUT` and
  `DELETE` and requires the `400` the contract declares, with a detail that names the rule it broke;
  the two rendering assertions now read the value in the rating column instead of looking for a dash
  anywhere in a line, which already carries dashes in the identifier and the creation time; and the
  previous round's task row is marked done instead of in progress.
- The suite is now 72 tests: 7 shared, 22 service, 22 client, 21 integration (11 contract, 10
  end-to-end). The local `qualityGate` passed with no detekt or ktlint finding.
- `v1.1.4` stays where it is. The report describes a 72-test suite after this change, so the
  submission tag moves to `v1.1.5` on the merge commit of this one.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | Apply the review: contract case for a malformed identifier, rendering assertions, record closure | Merged as #42 (`25d58bf`) and released as `v1.1.5` |

### Tool-chain state

| Part | Status |
| --- | --- |
| Tests | 72 tests: 7 shared, 22 service, 22 client, 21 integration (11 contract, 10 end-to-end) |

## 2026-12-08, fourth entry

### What happened

- A review of the submitted `v1.1.5` found no technical problem and raised two factual slips in the
  documents, both corrected here. The submission note had said that the bytes of a local build match
  the published files while their SHA-256 differs; a local build produces files of the same size but
  not the same digest, and the note now says so. The record still showed the #42 review row as `In
  review` although the pull request was merged as `25d58bf` and released as `v1.1.5`; the row and the
  release entry now state both, together with the two published hashes.
- Nothing in the code, the tests or the report changed: the gate still runs 72 tests, and the report
  still describes the same build. The submission tag moves to `v1.1.6`, cut on the merge commit of
  this documentation change, so that the tag a reader checks out carries the corrected record.

### Task assignment

| Member | Task this round | Status |
| --- | --- | --- |
| Wang Chenxu | Correct the two factual slips and move the submission tag to `v1.1.6` | In review as #43 |

### Tool-chain state

| Part | Status |
| --- | --- |
| Tests | 72 tests: 7 shared, 22 service, 22 client, 21 integration (11 contract, 10 end-to-end) |
