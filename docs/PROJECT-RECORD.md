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
| Wang Chenxu | Create the repository, configure branch protection, open the bootstrap PR | Repository, protection and bootstrap PR done; CI next |
| Xu Bowen | Review the API contract and approve pull requests | Waiting for the contract PR |
| Zhou Ruibo | Set up the board and prepare release verification | Board next; release verification later |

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
2. Create the stage cards on the board (G0–G7).
3. Add the CI workflow that runs the quality gate on every push and blocks merges when it fails.
