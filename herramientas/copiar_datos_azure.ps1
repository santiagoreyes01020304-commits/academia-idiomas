# Copia (una vez) los datos de la base local a la base de Azure y reinicia la aplicacion.
# Las credenciales se leen de la configuracion de Azure y nunca se muestran.
$ErrorActionPreference = 'Continue'
$herr = $PSScriptRoot
$raiz = (Resolve-Path (Join-Path $herr '..')).Path
$log = Join-Path $herr 'copia_datos_log.txt'
Start-Transcript -Path $log -Force | Out-Null
$reglaTemporal = $false
try {
    $env:Path = "C:\Program Files\Microsoft SDKs\Azure\CLI2\wbin;$env:Path"
    $jdk = Get-ChildItem "$env:USERPROFILE\.jdks" -Directory | Where-Object { $_.Name -match '21' -and (Test-Path "$($_.FullName)\bin\java.exe") } | Select-Object -First 1
    $env:JAVA_HOME = $jdk.FullName; $env:Path = "$($jdk.FullName)\bin;$env:Path"
    Write-Host "Java: $($jdk.Name)"
    $cfgArchivo = Join-Path $herr 'azure_publicacion.json'
    $cfg = Get-Content $cfgArchivo -Raw | ConvertFrom-Json
    Write-Host 'Leyendo la configuracion de Azure...'
    $ajustes = (& az webapp config appsettings list -g $cfg.grupo -n $cfg.app -o json 2>$null) | ConvertFrom-Json
    $dbUrl = ($ajustes | Where-Object name -eq 'DB_URL').value
    $dbUser = ($ajustes | Where-Object name -eq 'DB_USER').value
    $dbPass = ($ajustes | Where-Object name -eq 'DB_PASSWORD').value
    if (-not $dbUrl -or -not $dbPass) { throw 'No se pudieron leer DB_URL / DB_PASSWORD de Azure.' }
    Write-Host 'Configuracion leida (no se muestra).'
    Write-Host 'Permitiendo la IP actual de esta PC en el firewall de Azure SQL...'
    $miIp = (Invoke-RestMethod -Uri 'https://api.ipify.org' -TimeoutSec 20).ToString().Trim()
    # El proveedor de internet cambia la IP dentro del mismo bloque; se permite el bloque solo durante la copia.
    $bloque = ($miIp.Split('.')[0..2] -join '.')
    & az sql server firewall-rule create -g $cfg.grupo -s $cfg.servidorSql -n CopiaTemporal --start-ip-address "$bloque.0" --end-ip-address "$bloque.255" -o none
    $reglaTemporal = $true
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo actualizar el firewall de Azure SQL.' }
    Write-Host 'Firewall actualizado; esperando 60 s a que se aplique...'
    Start-Sleep 60
    $driver = Get-ChildItem "$env:USERPROFILE\.m2\repository\com\microsoft\sqlserver\mssql-jdbc" -Recurse -Filter 'mssql-jdbc-*.jar' | Where-Object { $_.Name -notmatch 'sources|javadoc' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $driver) { throw 'No se encontro mssql-jdbc en .m2' }
    Write-Host "Controlador: $($driver.Name)"
    $env:DESTINO_URL = $dbUrl; $env:DESTINO_USER = $dbUser; $env:DESTINO_PASSWORD = $dbPass
    Write-Host 'Copiando datos (puede tardar unos minutos)...'
    & java -cp $driver.FullName (Join-Path $herr 'MigrarDatos.java') (Join-Path $raiz 'src\main\resources\application.properties') (Join-Path $raiz 'application-local.properties')
    $codigo = $LASTEXITCODE
    Remove-Item Env:DESTINO_PASSWORD, Env:DESTINO_USER, Env:DESTINO_URL -ErrorAction SilentlyContinue
    $dbPass = $null; $ajustes = $null
    if ($codigo -ne 0) { throw "La copia de datos fallo (codigo $codigo)." }
    Write-Host 'Reiniciando la aplicacion en Azure...'
    & az webapp restart -g $cfg.grupo -n $cfg.app -o none
    $cfg | Add-Member -NotePropertyName datosCopiados -NotePropertyValue $true -Force
    [IO.File]::WriteAllText($cfgArchivo, ($cfg | ConvertTo-Json), (New-Object Text.UTF8Encoding $false))
    $url = "https://$($cfg.app).azurewebsites.net"
    [IO.File]::WriteAllText((Join-Path $herr 'URL_AZURE.txt'), $url, (New-Object Text.UTF8Encoding $false))
    Write-Host "LISTO. Datos copiados. Plataforma: $url"
} catch {
    Write-Host "ERROR: $($_.Exception.Message)"
} finally {
    if ($reglaTemporal) {
        & az sql server firewall-rule delete -g $cfg.grupo -s $cfg.servidorSql -n CopiaTemporal -o none 2>$null
        Write-Host 'Regla temporal del firewall eliminada.'
    }
    Stop-Transcript | Out-Null
}
Start-Sleep 5
