# Reads CSVs written by measure.ps1 and prints the mean, p50, p95, p99 and
# maximum for each operation.
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File scripts/perf/summarise.ps1 perf-18081.csv
#   powershell -ExecutionPolicy Bypass -File scripts/perf/summarise.ps1 perf-18081.csv perf-18082.csv
#
# One line per operation; the CSV is untouched.
param(
    [Parameter(Mandatory = $true, ValueFromRemainingArguments = $true)]
    [string[]]$Path
)

foreach ($file in $Path) {
    if (-not (Test-Path -LiteralPath $file)) { throw "no such file: $file" }
    "== $file"
    Import-Csv -LiteralPath $file |
        Group-Object operation |
        ForEach-Object {
            $values = @($_.Group | ForEach-Object { [double]$_.milliseconds } | Sort-Object)
            $n = $values.Count
            $mean = ($values | Measure-Object -Average).Average
            $p50 = $values[[int][math]::Floor(($n - 1) * 0.50)]
            $p95 = $values[[int][math]::Floor(($n - 1) * 0.95)]
            $p99 = $values[[int][math]::Floor(($n - 1) * 0.99)]
            $format = "{0}: n={1} mean={2:F2} p50={3:F2} p95={4:F2} p99={5:F2} max={6:F2}"
            $format -f $_.Name, $n, $mean, $p50, $p95, $p99, $values[$n - 1]
        }
}
