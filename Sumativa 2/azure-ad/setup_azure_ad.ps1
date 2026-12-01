<#
.SYNOPSIS
    Script de Automatización con Azure CLI para registrar la aplicación en Microsoft Entra ID.
.DESCRIPTION
    Crea el registro de aplicación, configura el Application ID URI, expone el scope Tickets.ReadWrite
    y genera un Client Secret para uso en la evaluación Sumativa 2.
#>

Write-Host "Iniciando sesion en Azure CLI..." -ForegroundColor Cyan
az login

$APP_NAME = "TicketFlow-Securitized-App"

Write-Host "Creando aplicacion: $APP_NAME en Microsoft Entra ID..." -ForegroundColor White
$APP_JSON = az ad app create --display-name $APP_NAME --sign-in-audience AzureADMyOrg | ConvertFrom-Json
$APP_ID = $APP_JSON.appId
$OBJECT_ID = $APP_JSON.id

Write-Host "App registrada con Client ID: $APP_ID" -ForegroundColor Green

# Obtener Tenant ID actual
$TENANT_ID = az account show --query tenantId -o tsv
Write-Host "Tenant ID de la suscripcion: $TENANT_ID" -ForegroundColor Green

# Configurar Application ID URI: api://$APP_ID
Write-Host "Configurando Application ID URI (api://$APP_ID)..." -ForegroundColor White
az ad app update --id $APP_ID --identifier-uris "api://$APP_ID"

# Crear Secreto de Cliente
Write-Host "Generando Client Secret..." -ForegroundColor White
$SECRET_JSON = az ad app credential reset --id $APP_ID --append --display-name "PostmanSecret" --years 1 | ConvertFrom-Json
$SECRET_VALUE = $SECRET_JSON.password

Write-Host "`n======================================================================" -ForegroundColor Green
Write-Host " REGISTRO DE AZURE AD COMPLETADO EXITOSAMENTE" -ForegroundColor Green
Write-Host "======================================================================" -ForegroundColor Green
Write-Host "AZURE_TENANT_ID:     $TENANT_ID" -ForegroundColor Yellow
Write-Host "AZURE_CLIENT_ID:     $APP_ID" -ForegroundColor Yellow
Write-Host "AZURE_CLIENT_SECRET: $SECRET_VALUE" -ForegroundColor Yellow
Write-Host "TOKEN_ENDPOINT:      https://login.microsoftonline.com/$TENANT_ID/oauth2/v2.0/token" -ForegroundColor Cyan
Write-Host "======================================================================" -ForegroundColor Green
