# Descarga los registros de la aplicacion en Azure y guarda los ultimos en herramientas\ultimo_log_azure.txt
$ErrorActionPreference = 'Continue'
$env:Path = "C:\Program Files\Microsoft SDKs\Azure\CLI2\wbin;$env:Path"
$cfg = Get-Content (Join-Path $PSScriptRoot 'azure_publicacion.json') -Raw | ConvertFrom-Json
& az webapp log config -g $cfg.grupo -n $cfg.app --docker-container-logging filesystem --level information -o none 2>$null
$zip = Join-Path $env:TEMP 'academia_logs.zip'; $dir = Join-Path $env:TEMP 'academia_logs'
Remove-Item $zip, $dir -Recurse -Force -ErrorAction SilentlyContinue
& az webapp log download -g $cfg.grupo -n $cfg.app --log-file $zip -o none
Expand-Archive $zip $dir -Force
$todos = Get-ChildItem $dir -Recurse -File
$lista = $todos | Sort-Object LastWriteTime -Descending | Select-Object -First 15 | ForEach-Object { "$($_.LastWriteTime.ToString('s'))  $($_.Length)  $($_.FullName.Substring($dir.Length))" }
$app = $todos | Where-Object { $_.Name -match 'default_docker|^spring\.' } | Sort-Object LastWriteTime -Descending | Select-Object -First 3
$salida = @('===== ARCHIVOS =====') + $lista
foreach ($a in $app) { $salida += "===== $($a.Name) ====="; $salida += (Get-Content $a.FullName -Tail 120) }
# Por seguridad se ocultan posibles valores sensibles
$salida = $salida -replace '(?i)(password|secret|api_key|DB_PASSWORD|JWT_SECRET|GEMINI_API_KEY)([=:]\s*)\S+', '$1$2***'
$salida | Set-Content (Join-Path $PSScriptRoot 'ultimo_log_azure.txt') -Encoding UTF8
Write-Host 'Registros guardados en herramientas\ultimo_log_azure.txt'
Start-Sleep 3
