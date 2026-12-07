# Measures the packaged service and writes one CSV row per request.
#
# Usage, from the repository root, with the release jar in the same folder:
#   powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1
#   powershell -ExecutionPolicy Bypass -File scripts/perf/measure.ps1 -Jar reading-list-service-1.0.0.jar -Port 18082
#
# Flags: -Jar <path> -Port <port> -Requests <count>
# It starts the service itself on a fresh database in %TEMP%, warms up with 50
# reads, then times 300 creates, 300 list calls and 300 reads by id.
param(
    [string]$Jar = "reading-list-service-1.0.1.jar",
    [int]$Port = 18081,
    [int]$Requests = 300
)

$ErrorActionPreference = "Stop"

# Windows PowerShell 5.1 hands the script a synchronization context, and blocking on an
# HttpClient task with .Result then deadlocks: the continuation waits for the very thread that is
# waiting for it, so the measurement never finishes. Dropping the context lets those continuations
# run on the thread pool. PowerShell 7 has no such context and is unaffected.
[System.Threading.SynchronizationContext]::SetSynchronizationContext($null)

Add-Type -AssemblyName System.Net.Http

$db = Join-Path $env:TEMP "perf-$Port.db"
Remove-Item -LiteralPath $db -ErrorAction SilentlyContinue
Remove-Item -LiteralPath "$db-wal" -ErrorAction SilentlyContinue
Remove-Item -LiteralPath "$db-shm" -ErrorAction SilentlyContinue
$env:RLS_PORT = "$Port"
$env:RLS_DB_PATH = $db

$out = Join-Path (Get-Location) "perf-$Port.csv"
$log = Join-Path $env:TEMP "perf-service-$Port.log"
$err = Join-Path $env:TEMP "perf-service-$Port.err"

# Start-Process joins this list into one command line, so a jar path that contains a space has to
# carry its own quotes; without them java receives only the part before the first space and exits
# on an unknown option. Resolved first so a relative -Jar works from any working directory.
$jarPath = (Resolve-Path -LiteralPath $Jar).Path

$start = @{
    FilePath = "java"
    ArgumentList = @("-jar", ('"{0}"' -f $jarPath))
    PassThru = $true
    RedirectStandardOutput = $log
    RedirectStandardError = $err
}
$proc = Start-Process @start

$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(10)
$watch = New-Object System.Diagnostics.Stopwatch
$base = "http://127.0.0.1:$Port"

function Send([string]$Method, [string]$Url, [string]$Body) {
    $watch.Restart()
    if ($Method -eq "POST") {
        $enc = [System.Text.Encoding]::UTF8
        $type = "application/json"
        $payload = [System.Net.Http.StringContent]::new($Body, $enc, $type)
        $answer = $client.PostAsync($Url, $payload).Result
    } else {
        $answer = $client.GetAsync($Url).Result
    }
    $watch.Stop()
    if (-not $answer.IsSuccessStatusCode) {
        throw "$Method $Url answered $([int]$answer.StatusCode)"
    }
    return $watch.Elapsed.TotalMilliseconds
}

try {
    $ready = $false
    for ($i = 0; $i -lt 80; $i++) {
        try {
            $answer = $client.GetAsync("$base/books").Result
            if ($answer.IsSuccessStatusCode) { $ready = $true; break }
        } catch { }
        Start-Sleep -Milliseconds 250
    }
    if (-not $ready) { throw "no answer on $base within 20 seconds" }

    $body = '{"title":"Perf Probe","author":"Measure","status":"TO_READ"}'

    # Warm up: the first requests pay for class loading and connection set-up.
    for ($i = 0; $i -lt 50; $i++) { Send "GET" "$base/books" $null | Out-Null }

    $rows = New-Object System.Collections.Generic.List[string]
    $rows.Add("operation,index,milliseconds")

    for ($i = 0; $i -lt $Requests; $i++) {
        $ms = Send "POST" "$base/books" $body
        $rows.Add(("create,{0},{1:F3}" -f $i, $ms))
    }
    for ($i = 0; $i -lt $Requests; $i++) {
        $ms = Send "GET" "$base/books" $null
        $rows.Add(("list,{0},{1:F3}" -f $i, $ms))
    }

    # Take one id from the entries just created.
    $all = $client.GetStringAsync("$base/books").Result
    $first = ($all | ConvertFrom-Json)[0].id
    for ($i = 0; $i -lt $Requests; $i++) {
        $ms = Send "GET" "$base/books/$first" $null
        $rows.Add(("getById,{0},{1:F3}" -f $i, $ms))
    }

    $rows | Set-Content -LiteralPath $out -Encoding UTF8
    "wrote $out"
    "rows: $($rows.Count - 1)"
} finally {
    $client.Dispose()
    if (-not $proc.HasExited) { $proc.Kill() }
}
