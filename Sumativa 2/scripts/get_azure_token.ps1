<#
.SYNOPSIS
    Script de obtención y verificación de tokens JWT desde Azure Active Directory (Microsoft Entra ID) o Mock Local.
.DESCRIPTION
    Realiza una solicitud OAuth 2.0 (Client Credentials Grant) a Microsoft Entra ID con tu suscripción
    Azure for Students, decodifica los claims del token JWT y lo copia al portapapeles para uso en Postman.
.EXAMPLE
    .\get_azure_token.ps1 -TenantId "e7d4a211-..." -ClientId "b5c2e109-..." -ClientSecret "K3x8Q~..."
    .\get_azure_token.ps1 -UseLocalMock
#>

param(
    [string]$TenantId = $env:AZURE_TENANT_ID,
    [string]$ClientId = $env:AZURE_CLIENT_ID,
    [string]$ClientSecret = $env:AZURE_CLIENT_SECRET,
    [string]$Scope = "",
    [switch]$UseLocalMock
)

Write-Host "======================================================================" -ForegroundColor Cyan
Write-Host "  OBTENCION DE TOKEN JWT - AZURE ACTIVE DIRECTORY (IDAAS) - DUOC UC  " -ForegroundColor Yellow
Write-Host "======================================================================" -ForegroundColor Cyan

if ($UseLocalMock -or ([string]::IsNullOrWhiteSpace($TenantId) -and [string]::IsNullOrWhiteSpace($env:AZURE_TENANT_ID))) {
    Write-Host "[MODO LOCAL]: Generando Token JWT desde el proveedor local en Spring Boot..." -ForegroundColor Yellow
    try {
        $mockUri = "http://localhost:8080/api/v1/auth/mock-token"
        $mockResponse = Invoke-RestMethod -Uri $mockUri -Method Post -TimeoutSec 5
        $token = $mockResponse.access_token
        Write-Host " Token JWT generado exitosamente por el proveedor local." -ForegroundColor Green
    } catch {
        Write-Host "No se pudo conectar al endpoint local ($mockUri). Verifique que Spring Boot este corriendo." -ForegroundColor Red
        Write-Host "Para usar Azure AD real, proporcione los parametros:" -ForegroundColor White
        Write-Host ".\get_azure_token.ps1 -TenantId <ID> -ClientId <ID> -ClientSecret <SECRET>" -ForegroundColor White
        exit 1
    }
} else {
    if ([string]::IsNullOrWhiteSpace($Scope)) {
        $Scope = "api://$ClientId/.default"
    }

    Write-Host "Conectando con Microsoft Entra ID (Azure AD)..." -ForegroundColor White
    Write-Host "Tenant ID:     $TenantId" -ForegroundColor Gray
    Write-Host "Client ID:     $ClientId" -ForegroundColor Gray
    Write-Host "Scope:         $Scope" -ForegroundColor Gray

    $tokenEndpoint = "https://login.microsoftonline.com/$TenantId/oauth2/v2.0/token"

    $body = @{
        grant_type    = "client_credentials"
        client_id     = $ClientId
        client_secret = $ClientSecret
        scope         = $Scope
    }

    try {
        $response = Invoke-RestMethod -Uri $tokenEndpoint -Method Post -Body $body -ContentType "application/x-www-form-urlencoded"
        $token = $response.access_token
        Write-Host " Token JWT obtenido exitosamente desde Azure Active Directory." -ForegroundColor Green
    } catch {
        Write-Host "Error al solicitar token a Azure AD:" -ForegroundColor Red
        Write-Host $_.Exception.Message -ForegroundColor Red
        if ($_.ErrorDetails.Message) {
            Write-Host $_.ErrorDetails.Message -ForegroundColor Red
        }
        exit 1
    }
}

# Decodificar el Payload del Token JWT para mostrar claims
try {
    $parts = $token.Split(".")
    if ($parts.Length -ge 2) {
        $payloadBase64 = $parts[1].Replace('-', '+').Replace('_', '/')
        switch ($payloadBase64.Length % 4) {
            2 { $payloadBase64 += "==" }
            3 { $payloadBase64 += "=" }
        }
        $payloadBytes = [Convert]::FromBase64String($payloadBase64)
        $payloadJson = [System.Text.Encoding]::UTF8.GetString($payloadBytes)
        $claims = $payloadJson | ConvertFrom-Json

        Write-Host "`n----------------------------------------------------------------------" -ForegroundColor DarkCyan
        Write-Host "  CLAIMS EXTRAIDOS DEL TOKEN JWT (AZURE AD):" -ForegroundColor Magenta
        Write-Host "----------------------------------------------------------------------" -ForegroundColor DarkCyan
        Write-Host "  Issuer (iss):    $($claims.iss)" -ForegroundColor White
        Write-Host "  Audience (aud):  $($claims.aud)" -ForegroundColor White
        Write-Host "  Subject (sub):   $($claims.sub)" -ForegroundColor White
        Write-Host "  Tenant ID (tid): $($claims.tid)" -ForegroundColor White
        Write-Host "  Roles:           $($claims.roles -join ', ')" -ForegroundColor White
        if ($claims.exp) {
            $expDate = [DateTimeOffset]::FromUnixTimeSeconds($claims.exp).LocalDateTime
            Write-Host "  Expira el:       $expDate" -ForegroundColor Yellow
        }
        Write-Host "----------------------------------------------------------------------`n" -ForegroundColor DarkCyan
    }
} catch {
    Write-Host "No se pudieron decodificar los claims del token (formato no estandar): $_" -ForegroundColor DarkGray
}

# Copiar al Portapapeles de Windows
try {
    Set-Clipboard -Value $token
    Write-Host "[OK] El Access Token ha sido copiado automaticamente al Portapapeles de Windows." -ForegroundColor Green
    Write-Host "     Puedes pegarlo directamente en Postman en: Authorization -> Bearer Token" -ForegroundColor Gray
} catch {
    Write-Host "Token JWT:" -ForegroundColor Cyan
    Write-Host $token -ForegroundColor Gray
}

Write-Host "`n======================================================================" -ForegroundColor Cyan
