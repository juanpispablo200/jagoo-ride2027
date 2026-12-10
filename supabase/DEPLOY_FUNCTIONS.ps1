# Script de despliegue de Supabase para RideApp (ejecutar en tu PowerShell de Windows)
# Uso:
#   $env:SUPABASE_ACCESS_TOKEN = "sbp_tu_token"
#   .\supabase\DEPLOY_FUNCTIONS.ps1

param(
    [string]$ProjectRef = "vrrimvhrootefjkenuzv"
)

$ErrorActionPreference = "Stop"

Write-Host "1. Enlazando proyecto $ProjectRef..." -ForegroundColor Cyan
supabase link --project-ref $ProjectRef

Write-Host "2. Aplicando migraciones pendientes..." -ForegroundColor Cyan
supabase db push

Write-Host "3. Desplegando las 5 Edge Functions..." -ForegroundColor Cyan
$functions = @(
    "assign-driver",
    "calculate-fare",
    "notify-trip-status",
    "process-payment",
    "send-fcm-notification"
)

foreach ($fn in $functions) {
    Write-Host "   -> Desplegando $fn..." -ForegroundColor Green
    supabase functions deploy $fn
}

Write-Host ""
Write-Host "Listo. Recuerda configurar el secret de Firebase para push reales:" -ForegroundColor Yellow
Write-Host '  supabase secrets set FIREBASE_SERVICE_ACCOUNT_JSON="$(Get-Content ruta\service-account.json -Raw)"'
