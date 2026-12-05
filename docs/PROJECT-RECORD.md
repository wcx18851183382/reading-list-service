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
