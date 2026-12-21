param(
    [string]$OutputPath = "",
    [string]$Password = "",
    [string]$Alias = "cuestionario-dev",
    [int]$ValidityDays = 365
)

$ErrorActionPreference = "Stop"

# Resolver ruta de keytool (JDK 17 por defecto o PATH)
$keytool = "C:\Program Files\jdk-17\bin\keytool.exe"
if (-not (Test-Path $keytool)) {
    $cmd = Get-Command keytool -ErrorAction SilentlyContinue
    if ($null -eq $cmd) {
        throw "No se encontro keytool. Instale JDK 17 o agregue JAVA_HOME\bin al PATH."
    }
    $keytool = $cmd.Source
}

# Resolver ruta de salida por defecto junto a CuestionarioApp\config\cuestionario-dev.p12
if ([string]::IsNullOrWhiteSpace($OutputPath)) {
    $scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
    $appRoot = Split-Path -Parent $scriptDir
    $OutputPath = Join-Path $appRoot "config\cuestionario-dev.p12"
}

$outputDir = Split-Path -Parent $OutputPath
if (-not (Test-Path $outputDir)) {
    New-Item -ItemType Directory -Force -Path $outputDir | Out-Null
}

# Obtener contrasena desde parametro, variable de entorno o prompt seguro (sin hardcodear)
if ([string]::IsNullOrWhiteSpace($Password)) {
    if (-not [string]::IsNullOrWhiteSpace($env:CUESTIONARIO_TLS_KEYSTORE_PASSWORD)) {
        $Password = $env:CUESTIONARIO_TLS_KEYSTORE_PASSWORD
    } else {
        $sec = Read-Host "Ingrese una contrasena para el KeyStore PKCS12 (min. 6 caracteres)" -AsSecureString
        $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
        try {
            $Password = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
        } finally {
            [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
        }
    }
}

if ([string]::IsNullOrWhiteSpace($Password) -or $Password.Length -lt 6) {
    throw "La contrasena del KeyStore debe tener al menos 6 caracteres."
}

if (Test-Path $OutputPath) {
    Remove-Item -Force $OutputPath
}

Write-Host "Generando certificado autofirmado de desarrollo (PKCS12) en: $OutputPath"

& $keytool -genkeypair `
    -alias $Alias `
    -keyalg RSA `
    -keysize 2048 `
    -storetype PKCS12 `
    -keystore $OutputPath `
    -storepass $Password `
    -keypass $Password `
    -validity $ValidityDays `
    -dname "CN=localhost, OU=Dev, O=CuestionarioApp, L=Buenos Aires, C=AR" `
    -ext "SAN=dns:localhost,ip:127.0.0.1"

if ($LASTEXITCODE -ne 0) {
    throw "keytool fallo con codigo $LASTEXITCODE."
}

Write-Host "[OK] KeyStore PKCS12 generado correctamente: $OutputPath"
Write-Host "Recuerde: NO suba archivos .p12 ni server.properties al repositorio (ya estan en .gitignore)."
