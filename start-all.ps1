# Starts every service in its own window, in the right order.
# Usage (from the project root):
#   $env:OPENAI_API_KEY="your-key"       # + optional TELEGRAM_* / DISCORD_* variables
#   powershell -ExecutionPolicy Bypass -File .\start-all.ps1
$root = $PSScriptRoot

function Wait-Port($port, $name) {
    Write-Host "Waiting for $name (port $port)..." -ForegroundColor Yellow
    while (-not (Test-NetConnection -ComputerName localhost -Port $port -InformationLevel Quiet -WarningAction SilentlyContinue)) {
        Start-Sleep -Seconds 3
    }
    Write-Host "$name is up." -ForegroundColor Green
}

function Start-Service($dir, $port, $name) {
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\$dir'; .\mvnw.cmd spring-boot:run '-Dmaven.test.skip=true'"
    Wait-Port $port $name
}

if (-not $env:OPENAI_API_KEY) {
    Write-Host "OPENAI_API_KEY is not set: the bot will not start." -ForegroundColor Red
}

docker compose -f "$root\docker-compose.yml" up -d
Wait-Port 9092 "kafka"
Wait-Port 8180 "keycloak"
Start-Service "config-service"    8888 "config-service"
Start-Service "discovery-service" 8761 "discovery-service"
Start-Service "customer-service"  8056 "customer-service"
Start-Service "ebank-service"     8057 "ebank-service"
Start-Service "gateway-service"   8080 "gateway-service"
Start-Service "credit-service"    8068 "credit-service"
Start-Service "notification-service" 8069 "notification-service"
Start-Service "ebank-bot"         9002 "ebank-bot"

Write-Host "All services started. Eureka: http://localhost:8761" -ForegroundColor Green
