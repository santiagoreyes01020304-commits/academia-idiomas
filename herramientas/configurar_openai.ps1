# AptiaDoc AI - Configura la clave de OpenAI en la variable de entorno OPENAI_API_KEY
# La clave se escribe de forma oculta y se guarda solo en tu usuario de Windows.
# No se guarda en el proyecto, en el repositorio ni en ningún archivo.
Write-Host ""
Write-Host "=== AptiaDoc AI: configuracion de la clave de OpenAI ===" -ForegroundColor Cyan
Write-Host "1. Entra en https://platform.openai.com/api-keys"
Write-Host "2. Pulsa 'Create new secret key' y copia la clave (empieza por sk-)"
Write-Host ""
$segura = Read-Host "Pega aqui tu clave (no se mostrara en pantalla)" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
try { $clave = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr).Trim() }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }

if ([string]::IsNullOrWhiteSpace($clave)) {
    Write-Host "No se escribio ninguna clave. No se cambio nada." -ForegroundColor Yellow
} elseif (-not $clave.StartsWith("sk-")) {
    Write-Host "La clave no empieza por 'sk-'. Revisa que copiaste la clave completa. No se cambio nada." -ForegroundColor Yellow
} else {
    [Environment]::SetEnvironmentVariable("OPENAI_API_KEY", $clave, "User")
    $fin = $clave.Substring($clave.Length - 4)
    Write-Host ""
    Write-Host "Listo. Clave guardada (termina en ...$fin)." -ForegroundColor Green
    Write-Host "Ahora CIERRA IntelliJ por completo y vuelve a abrirlo para que la reconozca."
}
$clave = $null
Write-Host ""
Read-Host "Pulsa Enter para cerrar"
