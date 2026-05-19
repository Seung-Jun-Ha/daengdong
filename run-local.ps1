# run-local.ps1 — load .env into process env and run gradle bootRun
param(
    [string]$EnvFile = ".env"
)
if (-not (Test-Path $EnvFile)) {
    Write-Host "Environment file '$EnvFile' not found. Copy .env.example to $EnvFile and edit values." -ForegroundColor Yellow
    exit 1
}
Get-Content $EnvFile | ForEach-Object {
    $_ = $_.Trim()
    if ([string]::IsNullOrWhiteSpace($_)) { return }
    if ($_.StartsWith('#')) { return }
    $kv = $_ -split('=',2)
    if ($kv.Count -lt 2) { return }
    $name = $kv[0].Trim()
    $value = $kv[1].Trim()
    [System.Environment]::SetEnvironmentVariable($name, $value, 'Process')
}
Write-Host "Environment variables loaded from $EnvFile. Starting application..." -ForegroundColor Green
& .\gradlew.bat bootRun
