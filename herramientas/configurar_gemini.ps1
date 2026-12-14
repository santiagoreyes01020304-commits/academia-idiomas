# AptiaDoc AI - Configura la clave de Google Gemini en la variable de entorno GEMINI_API_KEY
# La clave se escribe de forma oculta y se guarda solo en tu usuario de Windows.
# No se guarda en el proyecto, en el repositorio ni en ningún archivo.
Write-Host ""
Write-Host "=== AptiaDoc AI: configuracion de la clave de Google Gemini ===" -ForegroundColor Cyan
Write-Host "1. Entra en https://aistudio.google.com/apikey"
Write-Host "2. Pulsa 'Create API key' y copia la clave (normalmente empieza por AIza)"
Write-Host ""
$segura = Read-Host "Pega aqui tu clave (no se mostrara en pantalla)" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
try { $clave = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr).Trim() }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }

if ([string]::IsNullOrWhiteSpace($clave)) {
    Write-Host "No se escribio ninguna clave. No se cambio nada." -ForegroundColor Yellow
} else {
    $guardar = $true
    if (-not $clave.StartsWith("AIza")) {
        Write-Host "Aviso: la clave no empieza por 'AIza'. Revisa que copiaste la clave de Google AI Studio." -ForegroundColor Yellow
        $resp = Read-Host "Quieres guardarla de todos modos? (s/n)"
        if ($resp -ne "s") { $guardar = $false; Write-Host "No se cambio nada." -ForegroundColor Yellow }
    }
    if ($guardar) {
        [Environment]::SetEnvironmentVariable("GEMINI_API_KEY", $clave, "User")
        $fin = $clave.Substring($clave.Length - 4)
        Write-Host ""
        Write-Host "Listo. Clave guardada (termina en ...$fin)." -ForegroundColor Green
        Write-Host "Ahora CIERRA IntelliJ por completo y vuelve a abrirlo para que la reconozca."
    }
}
$clave = $null
Write-Host ""
Read-Host "Pulsa Enter para cerrar"
