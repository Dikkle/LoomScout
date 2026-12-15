param(
    [string]$DataRoot = (Join-Path $env:LOCALAPPDATA 'LoomScout'),
    [int]$FrontendPort = 5173,
    [int]$BackendPort = 8080,
    [int]$DatabasePort = 55436,
    [string]$ServiceConfig = (Join-Path $PSScriptRoot '.env'),
    [string]$RuntimeRoot = (Join-Path $PSScriptRoot '../Business-System-Windows-x64-20261103-Prospecting')
)
$ErrorActionPreference = 'Stop'
$DataRoot = [IO.Path]::GetFullPath($DataRoot)
if ($DataRoot -match '[^\x00-\x7F]' -or $DataRoot -eq [IO.Path]::GetPathRoot($DataRoot)) {
    throw 'Use an ASCII-only, non-root folder for LoomScout data.'
}
if (@($FrontendPort,$BackendPort,$DatabasePort | Sort-Object -Unique).Count -ne 3) { throw 'Ports must be distinct.' }
$runtime = (Resolve-Path -LiteralPath $RuntimeRoot).Path
$java = Join-Path $runtime 'runtime/bin/java.exe'
$postgres = Join-Path $runtime 'postgresql'
$pgLink = Join-Path $DataRoot 'postgresql-runtime'
$pgBin = Join-Path $pgLink 'bin'
$pgData = Join-Path $DataRoot 'postgres'
$backend = Join-Path $PSScriptRoot '.local/backend'
$mavenJar = Join-Path $PSScriptRoot 'backend-maven/target/loomscout-backend-0.0.1-SNAPSHOT.jar'
$frontend = Join-Path $PSScriptRoot 'frontend'
$vite = Join-Path $frontend 'node_modules/vite/bin/vite.js'
$node = (Get-Command node.exe).Source

function ReadConfig([string]$path) {
    $config = @{}
    if ($path -and (Test-Path -LiteralPath $path)) {
        foreach ($line in Get-Content -LiteralPath $path -Encoding UTF8) {
            if ($line -match '^([A-Z][A-Z0-9_]*)=(.*)$') { $config[$Matches[1]] = $Matches[2] }
        }
    }
    return $config
}
function CanConnect([int]$port) {
    try {
        $client = [Net.Sockets.TcpClient]::new()
        $client.Connect('127.0.0.1',$port)
        return $true
    } catch { return $false }
    finally { if ($client) { $client.Dispose() } }
}
function NewPassword {
    $bytes = New-Object byte[] 20
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) } finally { $random.Dispose() }
    return [BitConverter]::ToString($bytes).Replace('-','')
}
function RunPg([string]$tool, [string[]]$arguments) {
    $process = Start-Process -FilePath (Join-Path $pgBin "$tool.exe") -ArgumentList $arguments -Wait -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $DataRoot 'postgres-command.log') -RedirectStandardError (Join-Path $DataRoot 'postgres-command-error.log')
    if ($process.ExitCode -ne 0) {
        $detail = Get-Content -LiteralPath (Join-Path $DataRoot 'postgres-command-error.log') -Raw
        throw "$tool failed with exit code $($process.ExitCode). $detail"
    }
}
function WaitForApp([string]$url, $process, [string]$logPath) {
    $deadline = [DateTime]::UtcNow.AddSeconds(100)
    while ([DateTime]::UtcNow -lt $deadline -and -not $process.HasExited) {
        try {
            $status = Invoke-RestMethod -Uri $url -TimeoutSec 2
            if ($status.ok -and $status.app -eq 'LoomScout') { return }
        } catch {}
        Start-Sleep -Milliseconds 700
    }
    throw "LoomScout did not start. See $logPath"
}

if (-not (Test-Path -LiteralPath $vite) -or -not (Test-Path -LiteralPath (Join-Path $frontend 'dist/index.html'))) {
    throw 'Build the frontend before starting LoomScout. See README.md.'
}
if (-not (Test-Path -LiteralPath $mavenJar) -and -not (Test-Path -LiteralPath (Join-Path $backend 'classes/application.yml'))) {
    throw 'Build the backend before starting LoomScout. See README.md.'
}
foreach ($port in $FrontendPort,$BackendPort,$DatabasePort) {
    if (CanConnect $port) { throw "Port $port is in use." }
}

New-Item -ItemType Directory -Path $DataRoot -Force | Out-Null
# PostgreSQL resolves its bundled SQL and locale files through an ASCII path on Windows.
if (Test-Path -LiteralPath $pgLink) {
    $link = Get-Item -LiteralPath $pgLink -Force
    if ($link.LinkType -ne 'Junction' -or [IO.Path]::GetFullPath([string]$link.Target) -ne $postgres) {
        throw 'The data directory points to a different PostgreSQL runtime.'
    }
} else {
    New-Item -ItemType Junction -Path $pgLink -Target $postgres | Out-Null
}
$bootstrap = Join-Path $DataRoot 'bootstrap.env'
if (-not (Test-Path -LiteralPath $bootstrap)) {
    if (Test-Path -LiteralPath (Join-Path $pgData 'PG_VERSION')) { throw 'Missing bootstrap.env for this database.' }
    [IO.File]::WriteAllLines($bootstrap, @("DB_PASSWORD=$(NewPassword)"))
}
$local = ReadConfig $bootstrap
$env:PGPASSWORD = $local.DB_PASSWORD
$env:LOOMSCOUT_BACKEND_PORT = [string]$BackendPort
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://127.0.0.1:$DatabasePort/loomscout"
$env:SPRING_DATASOURCE_USERNAME = 'loomscout'
$env:SPRING_DATASOURCE_PASSWORD = $local.DB_PASSWORD
$settings = ReadConfig $ServiceConfig
$allowed = ReadConfig (Join-Path $PSScriptRoot '.env.example')
foreach ($key in $allowed.Keys) {
    if ($settings.ContainsKey($key)) { [Environment]::SetEnvironmentVariable($key,$settings[$key],'Process') }
}

$database = $null
$api = $null
$web = $null
try {
    if (-not (Test-Path -LiteralPath (Join-Path $pgData 'PG_VERSION'))) {
        $passwordFile = Join-Path $DataRoot 'init-password.tmp'
        [IO.File]::WriteAllText($passwordFile,$local.DB_PASSWORD,[Text.Encoding]::ASCII)
        try {
            RunPg 'initdb' @('-D',('"{0}"' -f $pgData),'-U','loomscout',('--pwfile="{0}"' -f $passwordFile),'--encoding=UTF8','--locale=C','--auth=scram-sha-256')
        } finally { Remove-Item -LiteralPath $passwordFile -Force }
    }
    $database = Start-Process -FilePath (Join-Path $pgBin 'postgres.exe') -ArgumentList @('-D',('"{0}"' -f $pgData),'-p',$DatabasePort,'-h','127.0.0.1') -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $DataRoot 'postgres.log') -RedirectStandardError (Join-Path $DataRoot 'postgres-error.log')
    $deadline = [DateTime]::UtcNow.AddSeconds(20)
    while (-not (CanConnect $DatabasePort) -and -not $database.HasExited -and [DateTime]::UtcNow -lt $deadline) { Start-Sleep -Milliseconds 300 }
    if ($database.HasExited -or -not (CanConnect $DatabasePort)) { throw 'PostgreSQL startup failed. See postgres-error.log.' }
    do {
        & (Join-Path $pgBin 'pg_isready.exe') -h 127.0.0.1 -p $DatabasePort -U loomscout -d postgres -q
        if ($LASTEXITCODE -eq 0) {break}
        Start-Sleep -Milliseconds 500
    } while ([DateTime]::UtcNow -lt $deadline.AddSeconds(60))
    $existing = & (Join-Path $pgBin 'psql.exe') -h 127.0.0.1 -p $DatabasePort -U loomscout -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='loomscout'"
    if ($LASTEXITCODE -ne 0) { throw 'Unable to query local PostgreSQL.' }
    if (($existing -join '') -notmatch '^\s*1\s*$') {
        RunPg 'createdb' @('-h','127.0.0.1','-p',$DatabasePort,'-U','loomscout','loomscout')
    }
    $apiArgs = if (Test-Path -LiteralPath $mavenJar) {
        @('-Dfile.encoding=UTF-8','-jar',('"{0}"' -f $mavenJar))
    } else {
        $classpath = (Join-Path $backend 'classes') + ';' + (Join-Path $backend 'lib/*')
        @('-Dfile.encoding=UTF-8','-cp',('"{0}"' -f $classpath),'com.devotedtex.crm.DevotedTexApplication')
    }
    $apiLog = Join-Path $DataRoot 'backend.log'
    $api = Start-Process -FilePath $java -ArgumentList $apiArgs -WindowStyle Hidden -PassThru -WorkingDirectory $PSScriptRoot `
        -RedirectStandardOutput $apiLog -RedirectStandardError (Join-Path $DataRoot 'backend-error.log')
    WaitForApp "http://127.0.0.1:$BackendPort/api/ping" $api $apiLog

    $frontLog = Join-Path $DataRoot 'frontend.log'
    $web = Start-Process -FilePath $node -ArgumentList @(('"{0}"' -f $vite),'preview','--configLoader','runner','--host','127.0.0.1','--strictPort','--port',$FrontendPort) `
        -WindowStyle Hidden -PassThru -WorkingDirectory $frontend -RedirectStandardOutput $frontLog -RedirectStandardError (Join-Path $DataRoot 'frontend-error.log')
    WaitForApp "http://127.0.0.1:$FrontendPort/api/ping" $web $frontLog
    $state = foreach ($process in $web,$api,$database) {
        @{id=$process.Id; started=$process.StartTime.ToUniversalTime().Ticks.ToString()}
    }
    $state | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $DataRoot 'processes.json') -Encoding UTF8
    Write-Output "LoomScout ready at http://localhost:$FrontendPort"
} catch {
    foreach ($process in $web,$api) {
        if ($process -and -not $process.HasExited) { $process.Kill() }
    }
    if ($database -and -not $database.HasExited) {
        RunPg 'pg_ctl' @('stop','-D',('"{0}"' -f $pgData),'-m','fast','-w')
    }
    throw
}
