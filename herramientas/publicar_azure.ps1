# =====================================================================
#  AcademiaIdiomas Enterprise - Publicacion en Microsoft Azure
#  - Compila el frontend (Angular) y el backend (Spring Boot) en un solo JAR.
#  - Crea (si no existen) los recursos GRATUITOS:
#      Azure SQL Database (oferta gratuita, se PAUSA al llegar al limite: nunca cobra)
#      App Service plan F1 (gratuito) con Java 21
#  - Configura la aplicacion (credenciales solo en la configuracion de Azure).
#  - Publica el JAR y copia los datos de la base local a Azure.
#  Se puede ejecutar de nuevo para publicar una version nueva (no duplica nada).
# =====================================================================
param([switch]$CopiarDatosDeNuevo, [switch]$SinPublicar)
# Errores de comandos externos se controlan por su codigo de salida (compatible con Windows PowerShell 5.1)
$ErrorActionPreference = 'Continue'
$ProgressPreference = 'SilentlyContinue'
$Host.UI.RawUI.WindowTitle = 'AcademiaIdiomas - Publicacion en Azure'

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

Write-Host ''
Write-Host ' ============================================================' -ForegroundColor Cyan
Write-Host '   AcademiaIdiomas Enterprise - Publicacion en Microsoft Azure' -ForegroundColor Cyan
Write-Host ' ============================================================' -ForegroundColor Cyan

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

if (-not $SinPublicar) {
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

}

# ---------------------------------------------------------------- 3. Sesion en Azure
Paso 'Iniciando sesion en Azure (se abrira el navegador la primera vez)'
& $script:AzExe account show 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host '    Inicie sesion en la ventana del navegador con su cuenta de Azure.' -ForegroundColor Yellow
    & $script:AzExe login --only-show-errors | Out-Null
    if ($LASTEXITCODE -ne 0) { Fallo 'No se pudo iniciar sesion en Azure.' }
}
$cuenta = (AzOk account show --query "{n:name,u:user.name}" -o json) | ConvertFrom-Json
Ok "Suscripcion: $($cuenta.n)  (usuario: $($cuenta.u))"
foreach ($ns in 'Microsoft.Web', 'Microsoft.Sql') {
    $estado = (& $script:AzExe provider show -n $ns --query registrationState -o tsv 2>$null)
    if ($estado -ne 'Registered') { Write-Host "    Registrando $ns (una sola vez)..."; AzOk provider register -n $ns --wait | Out-Null }
}

# ---------------------------------------------------------------- 4. Nombres (sin secretos)
if (Test-Path $cfgArchivo) {
    $cfg = Get-Content $cfgArchivo -Raw | ConvertFrom-Json
} else {
    $sufijo = (NuevaClave 5).ToLower() -replace '[^a-z0-9]', 'x'
    $cfg = [pscustomobject]@{
        grupo = 'rg-academiaidiomas'; region = 'eastus2'
        servidorSql = "sql-academiaidiomas-$sufijo"; baseDatos = 'AcademiaIdiomasDB'; adminSql = 'academiaadmin'
        plan = 'plan-academiaidiomas'; app = "academiaidiomas-$sufijo"; datosCopiados = $false
    }
    EscribirSinBom $cfgArchivo ($cfg | ConvertTo-Json)
}
$url = "https://$($cfg.app).azurewebsites.net"

# ---------------------------------------------------------------- 5. Recursos gratuitos
Paso "Creando o verificando los recursos en $($cfg.region)"
if (-not (AzExiste group show -n $cfg.grupo)) { AzOk group create -n $cfg.grupo -l $cfg.region | Out-Null }
Ok "Grupo de recursos: $($cfg.grupo)"

$claveSql = $null
if (AzExiste webapp show -g $cfg.grupo -n $cfg.app) {
    $claveSql = (& $script:AzExe webapp config appsettings list -g $cfg.grupo -n $cfg.app --query "[?name=='DB_PASSWORD'].value | [0]" -o tsv 2>$null)
}
$regiones = @('eastus2', 'eastus', 'centralus', 'southcentralus', 'westus2', 'westus3', 'canadacentral', 'brazilsouth')
if (-not (AzExiste sql server show -g $cfg.grupo -n $cfg.servidorSql)) {
    $claveSql = (NuevaClave 28) + 'Aa9'
    # Algunas regiones no aceptan servidores SQL nuevos en ciertos momentos: se prueba en otras.
    $creado = $false
    $base = $cfg.servidorSql -replace '-r\d+$', ''
    $intento = 0
    foreach ($reg in $regiones) {
        # Cada intento usa un nombre distinto: un intento fallido puede dejar el nombre reservado en otra region.
        $intento++
        $nombre = "$base-r$intento"
        $salidaSql = & $script:AzExe sql server create -g $cfg.grupo -n $nombre -l $reg -u $cfg.adminSql -p $claveSql 2>&1
        if ($LASTEXITCODE -eq 0) {
            $creado = $true
            $cfg.servidorSql = $nombre
            $cfg | Add-Member -NotePropertyName regionSql -NotePropertyValue $reg -Force
            EscribirSinBom $cfgArchivo ($cfg | ConvertTo-Json); break
        }
        $texto = ($salidaSql | Out-String)
        if ($texto -match 'RegionDoesNotAllowProvisioning|not accepting|NotAvailableForSubscription|ProvisioningDisabled|SubscriptionNotRegistered|InvalidResourceLocation|already exists') {
            Write-Host "    La region $reg no acepta servidores SQL ahora; probando otra..." -ForegroundColor Yellow; continue
        }
        Fallo ("Azure respondio con un error al crear el servidor SQL:`n" + (($salidaSql | Where-Object { $_ -is [System.Management.Automation.ErrorRecord] } | ForEach-Object { $_.ToString() }) -join "`n"))
    }
    if (-not $creado) { Fallo 'Ninguna region acepto el servidor SQL en este momento. Intente mas tarde.' }
} elseif (-not $claveSql) {
    $claveSql = (NuevaClave 28) + 'Aa9'
    AzOk sql server update -g $cfg.grupo -n $cfg.servidorSql -p $claveSql | Out-Null
}
Ok "Servidor SQL: $($cfg.servidorSql) ($(if ($cfg.regionSql) { $cfg.regionSql } else { $cfg.region }))"

if (-not (AzExiste sql server firewall-rule show -g $cfg.grupo -s $cfg.servidorSql -n PermitirServiciosAzure)) {
    AzOk sql server firewall-rule create -g $cfg.grupo -s $cfg.servidorSql -n PermitirServiciosAzure --start-ip-address 0.0.0.0 --end-ip-address 0.0.0.0 | Out-Null
}
try {
    $miIp = (Invoke-RestMethod -Uri 'https://api.ipify.org' -TimeoutSec 20).ToString().Trim()
    AzOk sql server firewall-rule create -g $cfg.grupo -s $cfg.servidorSql -n PcPublicacion --start-ip-address $miIp --end-ip-address $miIp | Out-Null
    Ok 'Acceso de esta PC a la base permitido'
} catch { Write-Host '    No se pudo obtener la IP publica de esta PC; la copia de datos podria fallar.' -ForegroundColor Yellow }

if (-not (AzExiste sql db show -g $cfg.grupo -s $cfg.servidorSql -n $cfg.baseDatos)) {
    AzOk sql db create -g $cfg.grupo -s $cfg.servidorSql -n $cfg.baseDatos `
        --edition GeneralPurpose --compute-model Serverless --family Gen5 --capacity 2 `
        --use-free-limit true --free-limit-exhaustion-behavior AutoPause --backup-storage-redundancy Local | Out-Null
}
# La base de datos se paso al nivel Basic (DTU) el 06/12/2026 por decision del propietario,
# pagado con el credito de Azure. Este script NUNCA elimina la base de datos.
$nivelBd = (& $script:AzExe sql db show -g $cfg.grupo -s $cfg.servidorSql -n $cfg.baseDatos --query "currentServiceObjectiveName" -o tsv 2>$null)
Ok "Base de datos: $($cfg.baseDatos) (nivel $nivelBd; no se modifica)"

if (-not (AzExiste appservice plan show -g $cfg.grupo -n $cfg.plan)) {
    # Si el plan gratuito no esta disponible en la region, se prueba en otras cercanas.
    $creado = $false
    $primera = if ($cfg.regionSql) { $cfg.regionSql } else { $cfg.region }
    foreach ($reg in (@($primera) + ($regiones | Where-Object { $_ -ne $primera }))) {
        $salidaPlan = & $script:AzExe appservice plan create -g $cfg.grupo -n $cfg.plan -l $reg --is-linux --sku F1 2>&1
        if ($LASTEXITCODE -eq 0) { $creado = $true; break }
        $ultimoErrorPlan = (($salidaPlan | Where-Object { $_ -is [System.Management.Automation.ErrorRecord] } | ForEach-Object { $_.ToString() }) -join ' ')
        Write-Host "    El plan gratuito no esta disponible en $reg; probando otra region..." -ForegroundColor Yellow
        Write-Host ("      Azure: " + $ultimoErrorPlan.Substring(0, [Math]::Min(300, $ultimoErrorPlan.Length))) -ForegroundColor DarkGray
    }
    if (-not $creado) { Fallo ('No se pudo crear el plan gratuito F1 en ninguna region. Ultimo mensaje de Azure: ' + $ultimoErrorPlan) }
}
# Decision del propietario: plan B1 (sin limite diario de CPU), pagado con el credito gratuito de Azure.
$skuActual = (& $script:AzExe appservice plan show -g $cfg.grupo -n $cfg.plan --query sku.name -o tsv 2>$null)
if ($skuActual -ne 'B1') { AzOk appservice plan update -g $cfg.grupo -n $cfg.plan --sku B1 | Out-Null }
Ok "Plan del servidor: $($cfg.plan) (B1)"

if (-not (AzExiste webapp show -g $cfg.grupo -n $cfg.app)) {
    AzOk webapp create -g $cfg.grupo -p $cfg.plan -n $cfg.app --runtime 'JAVA:21-java21' | Out-Null
}
Ok "Aplicacion web: $url"

# ---------------------------------------------------------------- 6. Configuracion (secretos solo en Azure)
Paso 'Configurando la aplicacion'
$jwt = (& $script:AzExe webapp config appsettings list -g $cfg.grupo -n $cfg.app --query "[?name=='JWT_SECRET'].value | [0]" -o tsv 2>$null)
if (-not $jwt) { $jwt = NuevaClave 64 }
$gemini = [Environment]::GetEnvironmentVariable('GEMINI_API_KEY', 'User')
if (-not $gemini) { Write-Host '    Aviso: no hay GEMINI_API_KEY en esta PC; AptiaDoc AI quedara sin configurar.' -ForegroundColor Yellow }
$dbUrl = "jdbc:sqlserver://$($cfg.servidorSql).database.windows.net:1433;database=$($cfg.baseDatos);encrypt=true;trustServerCertificate=false;hostNameInCertificate=*.database.windows.net;loginTimeout=60"
$ajustes = [ordered]@{
    SPRING_PROFILES_ACTIVE = 'nube'
    DB_URL = $dbUrl; DB_USER = $cfg.adminSql; DB_PASSWORD = $claveSql
    JWT_SECRET = $jwt
    APP_ORIGENES = $url
    TZ = 'America/Santo_Domingo'
}
if ($gemini) { $ajustes['GEMINI_API_KEY'] = $gemini }
$tmp = Join-Path $env:TEMP ("ajustes_" + [guid]::NewGuid().ToString('N') + '.json')
try {
    $lista = @($ajustes.GetEnumerator() | ForEach-Object { [ordered]@{ name = $_.Key; value = $_.Value; slotSetting = $false } })
    EscribirSinBom $tmp (ConvertTo-Json -InputObject $lista -Depth 3)
    AzOk webapp config appsettings set -g $cfg.grupo -n $cfg.app --settings "@$tmp" | Out-Null
} finally { Remove-Item $tmp -Force -ErrorAction SilentlyContinue }
AzOk webapp config set -g $cfg.grupo -n $cfg.app --startup-file 'java -Xmx400m -XX:+UseSerialGC -jar /home/site/wwwroot/app.jar --server.port=80' | Out-Null
AzOk webapp update -g $cfg.grupo -n $cfg.app --https-only true | Out-Null
AzOk webapp config set -g $cfg.grupo -n $cfg.app --always-on true | Out-Null
Ok 'Variables de configuracion guardadas en Azure (no se muestran)'

# ---------------------------------------------------------------- 7. Publicacion
if (-not $SinPublicar) {
    Paso 'Subiendo la aplicacion (puede tardar unos minutos)'
    # Azure a veces informa un fallo de arranque aunque la aplicacion si inicia; se verifica abajo.
    & $script:AzExe webapp deploy -g $cfg.grupo -n $cfg.app --src-path $jar.FullName --type jar --timeout 900000 2>$null | Out-Null
    if ($LASTEXITCODE -eq 0) { Ok 'Aplicacion subida' } else { Write-Host '    Aviso: Azure no confirmo el arranque; se comprueba directamente...' -ForegroundColor Yellow }
}

Paso 'Esperando a que la aplicacion inicie'
$lista = $false
for ($i = 1; $i -le 60 -and -not $lista; $i++) {
    try { $r = Invoke-WebRequest -Uri "$url/api/publico/planes" -UseBasicParsing -TimeoutSec 30; if ($r.StatusCode -eq 200) { $lista = $true } } catch { }
    if (-not $lista) { Write-Host "    ...iniciando ($($i * 10) s)"; Start-Sleep 10 }
}
if (-not $lista) { Fallo "La aplicacion no respondio. Revise los registros con: az webapp log tail -g $($cfg.grupo) -n $($cfg.app)" }
Ok 'La aplicacion responde'

# ---------------------------------------------------------------- 8. Copia de datos
if ($CopiarDatosDeNuevo -or -not $cfg.datosCopiados) {
    Paso 'Copiando los datos de la base local a Azure'
    $driver = Get-ChildItem "$env:USERPROFILE\.m2\repository\com\microsoft\sqlserver\mssql-jdbc" -Recurse -Filter 'mssql-jdbc-*.jar' | Where-Object { $_.Name -notmatch 'sources|javadoc' } |
              Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $driver) { Fallo 'No se encontro el controlador mssql-jdbc en .m2.' }
    $env:DESTINO_URL = $dbUrl; $env:DESTINO_USER = $cfg.adminSql; $env:DESTINO_PASSWORD = $claveSql
    & java -cp $driver.FullName (Join-Path $herr 'MigrarDatos.java') (Join-Path $raiz 'src\main\resources\application.properties')
    $codigo = $LASTEXITCODE
    Remove-Item Env:DESTINO_PASSWORD, Env:DESTINO_USER, Env:DESTINO_URL -ErrorAction SilentlyContinue
    if ($codigo -ne 0) { Fallo 'La copia de datos fallo.' }
    AzOk webapp restart -g $cfg.grupo -n $cfg.app | Out-Null
    $cfg | Add-Member -NotePropertyName datosCopiados -NotePropertyValue $true -Force
    EscribirSinBom $cfgArchivo ($cfg | ConvertTo-Json)
    Ok 'Datos copiados; aplicacion reiniciada'
    for ($i = 1; $i -le 40; $i++) { try { $r = Invoke-WebRequest -Uri "$url/api/publico/planes" -UseBasicParsing -TimeoutSec 30; if ($r.StatusCode -eq 200) { break } } catch { }; Start-Sleep 10 }
}

$claveSql = $null; $jwt = $null; $gemini = $null; $ajustes = $null
EscribirSinBom (Join-Path $herr 'URL_AZURE.txt') $url
Write-Host ''
Write-Host ' ============================================================' -ForegroundColor Green
Write-Host '   PLATAFORMA PUBLICADA EN INTERNET' -ForegroundColor Green
Write-Host ''
Write-Host "      $url" -ForegroundColor White
Write-Host ''
Write-Host '   Funciona desde cualquier telefono o red, con esta PC apagada.' -ForegroundColor Green
Write-Host ' ============================================================' -ForegroundColor Green
Start-Process $url
Read-Host ' Pulse Enter para cerrar'
