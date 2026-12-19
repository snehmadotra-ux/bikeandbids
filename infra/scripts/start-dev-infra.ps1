param(
    [switch]$VaultOnly
)

$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$realmFile = Join-Path $repoRoot "infra\keycloak\bike-and-bids-realm.json"
$vaultSetupScript = Join-Path $repoRoot "infra\vault\setup-vault.ps1"
$toolsDir = Join-Path $repoRoot ".tools"
$shellExe = (Get-Process -Id $PID).Path

function Test-PortListening([int]$Port) {
    return [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

# 1. Verify existing Java is available (do not download a duplicate JDK)
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Error "Java not found on PATH. Ensure your existing JDK is available on PATH."
}

# 2. Resolve HashiCorp Vault (prefers mise-managed binary, installs via mise if missing)
$vaultExe = $null
if (Get-Command mise -ErrorAction SilentlyContinue) {
    Push-Location $repoRoot
    try {
        $candidate = (mise which vault 2>$null | Out-String).Trim()
        if ($candidate -and (Test-Path $candidate)) {
            $vaultExe = $candidate
        } else {
            Write-Host "Installing HashiCorp Vault via mise..."
            mise install vault
            $vaultExe = (mise which vault).Trim()
        }
    } finally {
        Pop-Location
    }
}
if (-not $vaultExe) {
    $vaultCmd = Get-Command vault -ErrorAction SilentlyContinue
    if (-not $vaultCmd) {
        Write-Error "Neither 'vault' nor 'mise' was found on PATH."
    }
    $vaultExe = $vaultCmd.Source
}
$vaultDir = Split-Path $vaultExe -Parent
if ($env:PATH -notlike "*$vaultDir*") {
    $env:PATH = "$vaultDir;$env:PATH"
}

# 3. Start Vault dev server if not already listening on 8200, then initialize Transit + KV + policy
if (Test-PortListening 8200) {
    Write-Host "HashiCorp Vault already listening on http://127.0.0.1:8200"
} else {
    Write-Host "Starting HashiCorp Vault dev server on http://127.0.0.1:8200 ..."
    Start-Process $shellExe -ArgumentList "-NoExit", "-Command", "& '$vaultExe' server -dev '-dev-root-token-id=dev-root-token' '-dev-listen-address=127.0.0.1:8200'"

    $vaultReady = $false
    for ($i = 0; $i -lt 25; $i++) {
        try {
            $resp = Invoke-WebRequest -Uri "http://127.0.0.1:8200/v1/sys/health" -UseBasicParsing -ErrorAction Stop
            if ($resp.StatusCode -eq 200) {
                $vaultReady = $true
                break
            }
        } catch {
            Start-Sleep -Milliseconds 500
        }
    }
    if (-not $vaultReady) {
        Write-Error "Vault failed to respond on http://127.0.0.1:8200 within 12.5 seconds."
    }
}

$env:VAULT_ADDR = "http://127.0.0.1:8200"
$env:VAULT_TOKEN = "dev-root-token"
& $vaultSetupScript

if ($VaultOnly) {
    Write-Host ""
    Write-Host "Vault ready: http://127.0.0.1:8200 (Token: dev-root-token)"
    exit 0
}

# 4. Ensure Keycloak is available (auto-downloads into .tools\keycloak if missing)
function Resolve-KeycloakHome {
    $candidates = @()
    if ($env:KEYCLOAK_HOME) { $candidates += $env:KEYCLOAK_HOME }
    $candidates += "C:\keycloak"
    $candidates += (Join-Path $toolsDir "keycloak")

    foreach ($dir in $candidates) {
        if ($dir -and (Test-Path (Join-Path $dir "bin\kc.bat"))) {
            return $dir
        }
    }

    Write-Host "Keycloak not found locally. Downloading latest Keycloak release into $toolsDir ..."
    New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null
    $release = Invoke-RestMethod -Uri "https://api.github.com/repos/keycloak/keycloak/releases/latest" -Headers @{ "User-Agent" = "bike-and-bids-setup" }
    $asset = $release.assets | Where-Object { $_.name -match '^keycloak-[0-9]+\.[0-9]+\.[0-9]+\.zip$' } | Select-Object -First 1
    if (-not $asset) {
        Write-Error "Could not locate Keycloak zip asset in latest GitHub release."
    }

    $zipPath = Join-Path $toolsDir $asset.name
    Write-Host "Downloading $($asset.name)..."
    Invoke-WebRequest -Uri $asset.browser_download_url -OutFile $zipPath

    Write-Host "Extracting $($asset.name)..."
    if (Get-Command 7z -ErrorAction SilentlyContinue) {
        7z x $zipPath "-o$toolsDir" -y | Out-Null
    } else {
        Expand-Archive -Path $zipPath -DestinationPath $toolsDir -Force
    }
    Remove-Item $zipPath -Force

    $extracted = Get-ChildItem -Path $toolsDir -Directory -Filter "keycloak-*" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    $targetDir = Join-Path $toolsDir "keycloak"
    if (Test-Path $targetDir) { Remove-Item -Recurse -Force $targetDir }
    Rename-Item -Path $extracted.FullName -NewName "keycloak"
    return $targetDir
}

if (Test-PortListening 8180) {
    Write-Host "Keycloak already listening on http://localhost:8180"
} else {
    $keycloakHome = Resolve-KeycloakHome
    $kcBat = Join-Path $keycloakHome "bin\kc.bat"

    $importDir = Join-Path $keycloakHome "data\import"
    New-Item -ItemType Directory -Force -Path $importDir | Out-Null
    Copy-Item -Path $realmFile -Destination (Join-Path $importDir "bike-and-bids-realm.json") -Force

    Write-Host "Starting Keycloak on http://localhost:8180 (realm: bike-and-bids, db: postgres)..."
    $kcCmd = "`$env:KC_BOOTSTRAP_ADMIN_USERNAME = if (`$env:KC_BOOTSTRAP_ADMIN_USERNAME) { `$env:KC_BOOTSTRAP_ADMIN_USERNAME } else { 'admin' }; `$env:KC_BOOTSTRAP_ADMIN_PASSWORD = if (`$env:KC_BOOTSTRAP_ADMIN_PASSWORD) { `$env:KC_BOOTSTRAP_ADMIN_PASSWORD } else { 'admin' }; `$env:KC_DB = 'postgres'; `$env:KC_DB_URL = if (`$env:KC_DB_URL) { `$env:KC_DB_URL } else { 'jdbc:postgresql://localhost:5432/keycloak' }; `$env:KC_DB_USERNAME = if (`$env:KC_DB_USERNAME) { `$env:KC_DB_USERNAME } else { 'postgres' }; if (-not `$env:KC_DB_PASSWORD) { `$env:KC_DB_PASSWORD = '' }; & '$kcBat' start-dev --http-port=8180 --import-realm"
    Start-Process $shellExe -ArgumentList "-NoExit", "-Command", $kcCmd
}

Write-Host ""
Write-Host "Dev infrastructure launching:"
Write-Host "  - Vault UI / API : http://127.0.0.1:8200 (Token: dev-root-token)"
Write-Host "  - Keycloak       : http://localhost:8180 (Realm: bike-and-bids)"
