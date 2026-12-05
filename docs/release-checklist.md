# Release checklist
 
A release is a procedure, not an event. This file lists what has to be true before a
tag is pushed, and what to do if it turns out not to be.
 
## 1. Preconditions
 
- `main` is green: the `quality-gate` required status check passed on the exact commit
  that will be tagged.
- Every change in the release arrived through a reviewed pull request; nothing was
  pushed straight to `main`.
- The version string printed by `./gradlew printVersion` matches the version named in
  the report.
 
## 2. Tag
 
- Format: `vMAJOR.MINOR.PATCH`, first release `v1.0.0`.
- Annotated tag, not lightweight: `git tag -a v1.0.0 -m "Release v1.0.0"`.
- The tag is created on the merge commit that `quality-gate` passed on. If a commit
  lands after the check passed, the tag moves to the newer commit only after the check
  has run again.
- The tag name in the report, on the release page and in `build.gradle.kts` is one
  string, not three approximations of it.
 
## 3. Artefacts
 
| Artefact | Where it comes from | Why it is attached |
| --- | --- | --- |
| `reading-list-service-1.0.0.jar` | `./gradlew :service:shadowJar -PreleaseVersion=1.0.0` | The assessor can start the service without a build |
| `reading-list-client-1.0.0.jar` | `./gradlew :client:shadowJar -PreleaseVersion=1.0.0` | The client is a deliverable in its own right |
| `SHA256SUMS.txt` | the release workflow, from the two files above | The reader can check the download before running it |
| `release-reports` | CI artefact of the tagged run | Evidence of what passed |
 
## 4. Release notes
 
Four blocks, in this order:
 
1. What the release contains, in one sentence.
2. Merged pull requests, with numbers and titles.
3. How to run it: the command, the port, the database file it creates.
4. Known limitations, stated plainly. An empty section here would be dishonest.
 
## 5. Verification on a laboratory machine
 
Performed on a machine that has never built this project:
 
```bash
git clone --branch v1.0.0 https://github.com/wcx18851183382/reading-list-service.git
cd reading-list-service
./gradlew printVersion -PreleaseVersion=1.0.0     # must print 1.0.0
./gradlew clean qualityGate --no-daemon
./gradlew :service:shadowJar -PreleaseVersion=1.0.0
java -jar service/build/libs/reading-list-service-1.0.0.jar &
```
 
Then, against the running service:
 
- add one entry, read it back, change its status, delete it;
- submit a title of 201 characters and confirm the service answers `400` with the
  documented error body;
- request an identifier that does not exist and confirm `404`.
 
Record the command output as evidence. "It worked" is not evidence.
 
## 6. If something is wrong after tagging
 
- Do not delete and re-push the tag silently. A moved tag makes every earlier clone a
  lie.
- Withdraw the release page, note the reason in the project record, fix on a branch,
  pass the gate, then tag the next patch version.
- If the fault is in the pipeline rather than the code, the pipeline fix is its own
  pull request, reviewed like any other change.
