param(
    [string]$DataRoot = (Join-Path $env:LOCALAPPDATA 'LoomScout')
)
$ErrorActionPreference = 'Stop'
$state = Join-Path $DataRoot 'processes.json'
if (-not (Test-Path -LiteralPath $state)) { return }
$processes = @(Get-Content -LiteralPath $state -Raw | ConvertFrom-Json)
foreach ($index in 0..2) {
    $record = $processes[$index]
    $process = Get-Process -Id $record.id -ErrorAction SilentlyContinue
    if (-not $process -or $process.StartTime.ToUniversalTime().Ticks.ToString() -ne $record.started) { continue }
    if ($index -lt 2) {
        Stop-Process -Id $process.Id
    } else {
        $ctl = Join-Path $DataRoot 'postgresql-runtime/bin/pg_ctl.exe'
        & $ctl stop -D (Join-Path $DataRoot 'postgres') -m fast -w
        if ($LASTEXITCODE) { throw 'PostgreSQL stop failed.' }
    }
}
Remove-Item -LiteralPath $state -Force
