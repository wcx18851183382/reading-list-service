# Release verification — v1.0.0

Verified by: Zhou Ruibo (@Emr123-vs)
Date: 2026-12-06
Machine: Windows 11 (10.0.26200), OpenJDK 17.0.9 (Microsoft build)
Artifacts: downloaded from the v1.0.0 GitHub Release

## 1. Checksums

Local hashes were produced with `Get-FileHash -Algorithm SHA256` and compared with `SHA256SUMS.txt`.

| File | SHA256SUMS.txt | Local SHA256 | Match |
| --- | --- | --- | --- |
| reading-list-service-1.0.0.jar | 029a3e0bce56c39bb7037c25b9c675ee4c035a658f57cbd6abbc70d723b88827 | 029a3e0bce56c39bb7037c25b9c675ee4c035a658f57cbd6abbc70d723b88827 | yes |
| reading-list-client-1.0.0.jar | f37663b893a11f1e9abcf55e0f499c3d61041dad2c16bd65352f454f1a3b4abd | f37663b893a11f1e9abcf55e0f499c3d61041dad2c16bd65352f454f1a3b4abd | yes |

## 2. Service startup

    $env:RLS_PORT = "18090"
    $env:RLS_DB_PATH = "$env:TEMP\rls-verify.db"
    java -jar reading-list-service-1.0.0.jar

    [main] INFO com.readinglist.service - reading list service starting on 127.0.0.1:18090, database=C:\Users\EMR\AppData\Local\Temp\rls-verify.db
    [main] INFO ktor.application - Application started in 0.067 seconds.
    [DefaultDispatcher-worker-1] INFO ktor.application - Responding at http://127.0.0.1:18090

The service started on the requested port (18090) with the requested database file.

## 3. The five operations

All five commands were run against `http://127.0.0.1:18090`.

- `list` on an empty database printed `no books yet`.
- `add --title "Dune" --author "Frank Herbert" --status TO_READ` printed the new entry with a
  server-assigned id (a UUID, e.g. `a89655d4-7e6c-49ae-baa7-4424ab3194ca`), status TO_READ,
  rating `-`.
- `get <uuid>` printed the same book.
- `update <uuid> --title "Dune" --author "Frank Herbert" --status FINISHED --rating 5` changed
  the status to FINISHED and the rating to 5.
- `delete <uuid>` printed `deleted <uuid>`, and a following `list` printed `no books yet`.
- The client exited 0 for the delete.

**Note on the id form.** The assignment's manual uses `1` as the id. The released server assigns
UUIDs, so `get 1` / `update 1` / `delete 1` are rejected with
`Validation failed: id must be a UUID` (exit code 2); using the id printed by `add` works.
This is a mismatch between the manual example and the released server, not a service failure.

## 4. Client exit codes

| Scenario | Exit code |
| --- | --- |
| `list` after the service was stopped | 3 (`cannot reach the service at ...`) |
| `delete <uuid>` after a successful delete | 0 |
| `get 1` / `update 1` / `delete 1` (non-UUID id) | 2 (`Validation failed: id must be a UUID`) |

## 5. Release notes

The release page shows both parts: the hand-written notes (the content of
`docs/release-notes-v1.0.0.md`) followed by the auto-generated `What's Changed` and
`New Contributors` sections.

## 6. Conclusion

The checksums match, the service starts on the configured port, the five operations work, the
client exit codes behave as documented (0 success, 2 validation, 3 unreachable), and the release
notes contain both the hand-written and generated parts. The only discrepancy is the id form in
the manual example (integer vs UUID).
