$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$policyFile = Join-Path $PSScriptRoot "bike-and-bids-policy.hcl"

if (-not (Get-Command vault -ErrorAction SilentlyContinue)) {
    if (Get-Command mise -ErrorAction SilentlyContinue) {
        Push-Location $repoRoot
        try {
            $vaultExe = (mise which vault 2>$null | Out-String).Trim()
        } finally {
            Pop-Location
        }
        if ($vaultExe -and (Test-Path $vaultExe)) {
            $env:PATH = "$(Split-Path $vaultExe -Parent);$env:PATH"
        }
    }
}

if (-not (Get-Command vault -ErrorAction SilentlyContinue)) {
    Write-Error "HashiCorp Vault CLI not found. Run 'mise install vault' in $repoRoot."
}

if (-not $env:VAULT_ADDR) {
    $env:VAULT_ADDR = "http://127.0.0.1:8200"
}
if (-not $env:VAULT_TOKEN) {
    $env:VAULT_TOKEN = "dev-root-token"
}

Write-Host "Checking Vault at $env:VAULT_ADDR ..."
vault status | Out-Null

$secretsList = vault secrets list -format=json | ConvertFrom-Json

if (-not $secretsList.PSObject.Properties['transit/']) {
    Write-Host "Enabling Transit secrets engine..."
    vault secrets enable transit | Out-Null
} else {
    Write-Host "Transit secrets engine already enabled."
}

Write-Host "Ensuring transit key 'bikefax-pii' (aes256-gcm96) exists..."
vault write -f transit/keys/bikefax-pii type="aes256-gcm96" | Out-Null

if (-not $secretsList.PSObject.Properties['secret/']) {
    Write-Host "Enabling KV v2 at secret/..."
    vault secrets enable -path=secret kv-v2 | Out-Null
} else {
    Write-Host "KV secrets engine at secret/ already enabled."
}

Write-Host "Seeding dev configuration into secret/bike-and-bids-backend..."
vault kv put secret/bike-and-bids-backend `
    app.verification.api-setu-client-id="dev-apisetu-client" `
    app.verification.api-setu-client-secret="dev-apisetu-secret" `
    app.verification.aggregator-api-key="dev-aggregator-key" `
    spring.security.oauth2.client.registration.keycloak.client-secret="dev-keycloak-bff-secret" | Out-Null

if (Test-Path $policyFile) {
    Write-Host "Writing least-privilege policy 'bike-and-bids-backend'..."
    vault policy write bike-and-bids-backend $policyFile | Out-Null
}

Write-Host "Vault initialization complete."
