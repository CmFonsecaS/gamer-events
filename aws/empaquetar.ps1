# Empaqueta el código del proyecto (sin compilados, secretos ni historial de Git) para copiarlo
# a la máquina virtual. Uso, desde la carpeta del proyecto:
#   powershell -ExecutionPolicy Bypass -File aws\empaquetar.ps1
# Genera gamer-events.tar.gz en la carpeta del proyecto.
$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)
tar.exe -czf gamer-events.tar.gz `
  --exclude=.git --exclude=.env --exclude=target --exclude=.sonar --exclude=.vscode --exclude=.idea `
  --exclude=gamer-events.tar.gz `
  .env.example .gitattributes .gitignore README.md docker-compose.yml docker-compose.aws.yml `
  aws backend database frontend
Write-Host "Paquete listo: $(Resolve-Path gamer-events.tar.gz)"
