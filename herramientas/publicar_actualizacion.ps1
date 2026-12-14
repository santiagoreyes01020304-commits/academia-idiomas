# =====================================================================
#  AcademiaIdiomas Enterprise - Publicar SOLO una nueva version del codigo
#  - Compila el frontend y el backend y sube el JAR a la aplicacion existente.
#  - NO crea, cambia ni elimina recursos: ni la base de datos, ni el plan,
#    ni las variables de configuracion. Los datos de Azure no se tocan.
# =====================================================================
# Errores de comandos externos se controlan por su codigo de salida (compatible con Windows PowerShell 5.1)
$ErrorActionPreference = 'Continue'
$ProgressPreference = 'SilentlyContinue'
$Host.UI.RawUI.WindowTitle = 'AcademiaIdiomas - Publicar nueva version'

$herr = $PSScriptRoot
$raiz = (Resolve-Path (Join-Path $herr '..')).Path
$cfgArchivo = Join-Path $herr 'azure_publicacion.json'

function Paso($t) { Write-Host ''; Write-Host " >> $t" -ForegroundColor Cyan }
function Ok($t)   { Write-Host "    [OK] $t" -ForegroundColor Green }
function Fallo($t) { Write-Host ''; Write-Host " ERROR: $t" -ForegroundColor Red; Read-Host ' Pulse Enter para salir'; exit 1 }
function NuevaClave([int]$n) {
    $c = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789'
    $b = New-Object byte[] $n; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
    -join ($b | ForEach-Object { $c[$_ % $c.Length] })
}
# Ejecuta az; si falla, muestra solo el mensaje de Azure (nunca los argumentos, que pueden llevar claves).
function AzOk {
    $salida = & $script:AzExe @args 2>&1
    if ($LASTEXITCODE -ne 0) {
        $msg = ($salida | Where-Object { $_ -is [System.Management.Automation.ErrorRecord] } | ForEach-Object { $_.ToString() }) -join "`n"
        Fallo ("Azure respondio con un error en: az " + $args[0] + ' ' + $args[1] + "`n" + $msg)
    }
    return ($salida | Where-Object { $_ -isnot [System.Management.Automation.ErrorRecord] })
}
function AzExiste { & $script:AzExe @args 2>$null | Out-Null; return ($LASTEXITCODE -eq 0) }
function EscribirSinBom($ruta, $texto) { [IO.File]::WriteAllText($ruta, $texto, (New-Object Text.UTF8Encoding $false)) }

# ---------------------------------------------------------------- 1. Herramientas
Paso 'Verificando herramientas'
$jdk = Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
       Where-Object { $_.Name -match '21' -and (Test-Path "$($_.FullName)\bin\java.exe") } | Select-Object -First 1
if (-not $jdk) { Fallo 'No se encontro un JDK 21 en la carpeta .jdks del usuario.' }
$env:JAVA_HOME = $jdk.FullName
$env:Path = "$($jdk.FullName)\bin;$env:Path"
Ok "Java: $($jdk.Name)"

if (-not (Get-Command npx -ErrorAction SilentlyContinue)) { Fallo 'No se encontro Node.js (npx).' }
Ok 'Node.js disponible'

$azWbin = 'C:\Program Files\Microsoft SDKs\Azure\CLI2\wbin'
if (Test-Path $azWbin) { $env:Path = "$azWbin;$env:Path" }
if (-not (Get-Command az -CommandType Application -ErrorAction SilentlyContinue)) {
    Write-Host '    Instalando Azure CLI (Microsoft) con winget. Solo ocurre la primera vez...' -ForegroundColor Yellow
    winget install --id Microsoft.AzureCLI -e --accept-source-agreements --accept-package-agreements
    if (Test-Path $azWbin) { $env:Path = "$azWbin;$env:Path" }
    if (-not (Get-Command az -CommandType Application -ErrorAction SilentlyContinue)) { Fallo 'No se pudo instalar Azure CLI.' }
}
$script:AzExe = (Get-Command az -CommandType Application | Select-Object -First 1).Source
& $script:AzExe config set core.only_show_errors=true 2>$null | Out-Null
Ok 'Azure CLI disponible'

# ---------------------------------------------------------------- 2. Compilacion
Paso 'Compilando el frontend (Angular, version de produccion)'
Push-Location (Join-Path $raiz 'frontend')
& npx ng build --configuration production
$codigo = $LASTEXITCODE
Pop-Location
if ($codigo -ne 0) { Fallo 'La compilacion del frontend fallo.' }
$dist = Join-Path $raiz 'frontend\dist\frontend\browser'
if (-not (Test-Path "$dist\index.html")) { Fallo "No se encontro $dist\index.html" }
Ok 'Frontend compilado'

Paso 'Compilando el backend (Spring Boot) con el frontend incluido'
# Se compila en una copia temporal para no tocar la carpeta target que usa IntelliJ.
$build = Join-Path $env:TEMP 'academiaidiomas_build'
if (Test-Path $build) { Remove-Item $build -Recurse -Force }
New-Item -ItemType Directory -Force -Path $build | Out-Null
foreach ($x in 'src', '.mvn') { Copy-Item (Join-Path $raiz $x) (Join-Path $build $x) -Recurse -Force }
foreach ($x in 'pom.xml', 'mvnw.cmd', 'mvnw') { if (Test-Path (Join-Path $raiz $x)) { Copy-Item (Join-Path $raiz $x) $build -Force } }
# La conexion local (con su contrasena) no viaja a la nube: en Azure se usan las variables DB_*.
$propsBuild = Join-Path $build 'src\main\resources\application.properties'
if (Test-Path $propsBuild) {
    $lineas = Get-Content $propsBuild | Where-Object { $_ -notmatch '^\s*spring\.datasource\.(url|username|password)\s*=' }
    EscribirSinBom $propsBuild (($lineas -join "`r`n") + "`r`n")
}
Push-Location $build
& .\mvnw.cmd -q -DskipTests clean compile
if ($LASTEXITCODE -ne 0) { Pop-Location; Fallo 'La compilacion del backend fallo.' }
$static = Join-Path $build 'target\classes\static'
New-Item -ItemType Directory -Force -Path $static | Out-Null
Copy-Item -Path "$dist\*" -Destination $static -Recurse -Force
& .\mvnw.cmd -q -DskipTests package
$codigo = $LASTEXITCODE
Pop-Location
if ($codigo -ne 0) { Fallo 'El empaquetado del backend fallo.' }
$jar = Get-ChildItem (Join-Path $build 'target') -Filter '*.jar' | Where-Object { $_.Name -notlike '*.original' } | Select-Object -First 1
if (-not $jar) { Fallo 'No se genero el archivo JAR.' }
$tieneFront = (& jar tf $jar.FullName) -contains 'BOOT-INF/classes/static/index.html'
if (-not $tieneFront) { Fallo 'El JAR no incluye el frontend.' }
Ok ("JAR listo: {0} ({1:N1} MB)" -f $jar.Name, ($jar.Length / 1MB))



# ---------------------------------------------------------------- 3. Sesion en Azure
Paso 'Iniciando sesion en Azure (se abrira el navegador la primera vez)'
& $script:AzExe account show 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host '    Inicie sesion en la ventana del navegador con su cuenta de Azure.' -ForegroundColor Yellow
    & $script:AzExe login --only-show-errors | Out-Null
    if ($LASTEXITCODE -ne 0) { Fallo 'No se pudo iniciar sesion en Azure.' }
}

$cfg = Get-Content $cfgArchivo -Raw | ConvertFrom-Json
$url = "https://$($cfg.app).azurewebsites.net"
if (-not (AzExiste webapp show -g $cfg.grupo -n $cfg.app)) { Fallo "No existe la aplicacion $($cfg.app) en Azure." }

# Copia del JAR nuevo, por si hay que comparar o volver a subirlo
$respaldo = Join-Path $herr 'respaldo_2026-12-06'
New-Item -ItemType Directory -Force -Path $respaldo | Out-Null
Copy-Item $jar.FullName (Join-Path $respaldo ('app_nueva_' + (Get-Date -Format 'yyyyMMdd_HHmm') + '.jar')) -Force

Paso 'Subiendo la nueva version (puede tardar unos minutos)'
& $script:AzExe webapp deploy -g $cfg.grupo -n $cfg.app --src-path $jar.FullName --type jar --timeout 900000 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) { Ok 'Aplicacion subida' } else { Write-Host '    Aviso: Azure no confirmo el arranque; se comprueba directamente...' -ForegroundColor Yellow }

Paso 'Esperando a que la aplicacion inicie'
$lista = $false
for ($i = 1; $i -le 60 -and -not $lista; $i++) {
    try { $r = Invoke-WebRequest -Uri "$url/api/publico/planes" -UseBasicParsing -TimeoutSec 30; if ($r.StatusCode -eq 200) { $lista = $true } } catch { }
    if (-not $lista) { Write-Host "    ...iniciando ($($i * 10) s)"; Start-Sleep 10 }
}
$estadoFinal = if ($lista) { 'PUBLICADO_OK' } else { 'NO_RESPONDE' }
EscribirSinBom (Join-Path $herr 'resultado_publicacion.txt') ($estadoFinal + ' ' + (Get-Date -Format s))
if (-not $lista) { Fallo "La aplicacion no respondio. Revise los registros con ver_logs_azure.bat" }
Ok "La nueva version responde en $url"
Read-Host ' Pulse Enter para cerrar'
