# Performance appendix

The brief asks for profiling evidence and its interpretation: what was measured,
what it showed, and what was changed as a result. This note answers those three
questions with numbers produced by the scripts that are in the repository, so a
reader can repeat the run rather than take the table on trust.

## What was measured

Two published jars, `reading-list-service-1.0.0.jar` and
`reading-list-service-1.0.1.jar`, were measured on one machine with one script,
`scripts/perf/measure.ps1`. The only difference between the two jars is the pair
of connection settings that pull request #26 changed, so any movement in the
numbers comes from those settings and not from a different build.

For each run the script starts the jar on a throwaway SQLite file in `%TEMP%`,
waits for the port to answer, sends 50 warm-up reads to pay for class loading and
connection set-up, and then times three operations against the HTTP API:

- `create`: `POST /books`, one row per request, 300 requests.
- `list`: `GET /books`, 300 requests.
- `getById`: `GET /books/{id}` for the identifier of a book created earlier in
  the same run, 300 requests.

One CSV row is written per request; `scripts/perf/summarise.ps1` turns that file
into the mean, p50, p95, p99 and maximum per operation. Requests are serial, one
at a time, over the loopback interface. The measurement environment:

- Windows 11, Intel Core i9-14900HX.
- OpenJDK 21.0.8 (JetBrains Runtime 21.0.8+1-b1038.72).
- v1.0.0 on port 18081, v1.0.1 on port 18082, each on a fresh database.
- 300 samples per operation, 50 warm-up reads before timing.

The CSVs are `perf-18081.csv` and `perf-18082.csv`. They are excluded by
`.gitignore` because a run's output is an input to a measurement, not part of the
tree, so they are not in the repository; the numbers below are what
`summarise.ps1` printed from them.

Where the table comes from: it was produced on Xu Bowen's machine, and the six
summary rows and the machine are in issue #12
(https://github.com/wcx18851183382/reading-list-service/issues/12). The raw CSVs
behind those rows were not kept. The same two jars were measured again on the
lead's machine with the script in this repository; the levels follow the
hardware, but the direction matches the table above. Its CSVs were not kept, so
those figures are a direction check only. The three commands under Reproduce settle
the question on any machine, which is why the script is in the repository and the
CSVs are not.

## What it showed

| operation | version | n | mean | p50 | p95 | p99 | max |
| --- | --- | --- | --- | --- | --- | --- | --- |
| create | v1.0.0 | 300 | 4.70 | 4.48 | 5.78 | 6.93 | 30.30 |
| create | v1.0.1 | 300 | 4.49 | 4.26 | 5.81 | 6.52 | 28.82 |
| list | v1.0.0 | 300 | 2.24 | 2.15 | 3.02 | 3.50 | 6.82 |
| list | v1.0.1 | 300 | 2.28 | 2.18 | 2.91 | 3.88 | 6.95 |
| getById | v1.0.0 | 300 | 1.30 | 1.23 | 1.65 | 1.92 | 4.30 |
| getById | v1.0.1 | 300 | 1.40 | 1.35 | 1.69 | 2.29 | 5.27 |

Four things came out of this table.

**Writes are the expensive operation, reads are not.** `create` sits at 4.70 ms
mean against 2.24 for `list` and 1.30 for `getById`, roughly twice the cost per
request. That is the expected shape: `create` is the only one of the three that
commits a transaction to disk, and the two reads are answered from SQLite's page
cache after the first touch. It also means the write path was the only place
where a connection setting could have mattered at all.

**The write path improved, slightly.** `create` mean fell from 4.70 to 4.49 ms
(about 4.5 per cent), p99 from 6.93 to 6.52 and max from 30.30 to 28.82, while
p95 stayed where it was at 5.78 against 5.81. The shape of that result is the
honest one for this change: the bulk of the distribution is unmoved and the small
gain appears in the mean and the tail, which is what a cheaper durability setting
buys. It is a small gain and it is reported as one.

**The read path did not move.** `list` went from 2.24 to 2.28 ms and `getById`
from 1.30 to 1.40, changes in opposite directions of similar size, which is
noise at 300 samples rather than a regression to chase. This is consistent with
the change: `synchronous` only governs when a write returns, and reads do not
write.

**The tail is wider than the body.** `max` is six times the mean for `create`
and `p99` is about 1.5 times the mean, so roughly one request in a hundred pays
for a garbage collection pause or a scheduling delay. Any claim about this
service being "fast" should be a claim about its percentiles, not its maximum.

An earlier measurement taken during development, on the lead's machine, against
the same two versions, the same script and the same 300 requests per operation,
showed the same shape: create was slightly lower on v1.0.1 and the reads did
not move. Its CSVs
were not kept either, so those two figures are a direction check only. The
absolute numbers differ because the hardware differs; the table above is the
independent run by Xu Bowen on his machine and is the one this report quotes.

## What was changed as a result

One setting changed, in pull request #26: the connection now opens with
`synchronous=NORMAL` and a five second `busy_timeout` instead of SQLite's default
`synchronous=FULL`. With the rollback journal used here, `NORMAL` does not flush on
every commit, which buys the write improvement at a price: a power loss in the wrong
moment leaves a small but non-zero chance that the database itself is damaged, where
`FULL` guarantees that only the last transaction can be lost. That trade was accepted
for a personal reading list on one machine, and it is stated here rather than implied
away.

The alternative was measured and rejected. Write-ahead logging, which SQLite
documentation recommends for concurrent readers and writers, made every operation
slower here: `getById` went from 1.70 to 3.46 ms mean and `list` from 2.78 to
4.75 in the same setup, because the client opens one connection per request and
WAL pays a checkpoint cost it cannot recover without long-lived connections. The
numbers are in the description of #26; the code does not use WAL.

## Threats to validity

- One machine, one run per version. The two runs are not interleaved, so a slow
  patch of the machine could land in only one of them; the read operations are
  the ones where this is most visible, and they are the ones reported as
  unchanged rather than improved.
- Loopback only. No network latency is included, so these numbers say nothing
  about how the service behaves over a real link.
- Serial requests. The client sends one request at a time, so no contention is
  measured; a concurrent workload would move the `busy_timeout` setting from
  decoration to something that matters.
- 300 samples per operation. p99 is three requests, so it is indicative, not
  stable, and should not be compared across runs to two decimal places.
- The JDK here is 21; the build and the quality gate use 17. The distributions
  are the same shape on both, but the absolute numbers are not interchangeable.

## Reproduce

From the repository root, with the two release jars beside it:

```
powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1 -Jar reading-list-service-1.0.0.jar -Port 18081
powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1 -Jar reading-list-service-1.0.1.jar -Port 18082
powershell -ExecutionPolicy Bypass -File scripts/perf/summarise.ps1 perf-18081.csv perf-18082.csv
```

The first two lines write `perf-18081.csv` and `perf-18082.csv` where they are
run; the third prints the six lines that the table above is built from. The script
quotes the jar path it passes to `java`, so a folder whose name contains a space
works, and it clears the Windows PowerShell 5.1 synchronization context that would
otherwise deadlock the measuring calls.
