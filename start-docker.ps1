# start-docker.ps1 — build and start MySQL + python-service via Docker Compose
Write-Host "Building and starting Docker services..."
& docker-compose up -d --build
if ($LASTEXITCODE -ne 0) { Write-Host "docker-compose failed" -ForegroundColor Red; exit 1 }
Write-Host "Waiting for MySQL to become healthy (up to 60s)..."
$timeout = 60
$elapsed = 0
while ($elapsed -lt $timeout) {
    $status = docker inspect --format='{{json .State.Health.Status}}' $(docker-compose ps -q mysql) 2>$null | Out-String
    if ($status -match '"healthy"') { Write-Host "MySQL is healthy." -ForegroundColor Green; break }
    Start-Sleep -Seconds 2
    $elapsed += 2
}
Write-Host "Docker services started."
