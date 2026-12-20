#!/usr/bin/env bash
# Instala y levanta Gamer Events en una máquina virtual Ubuntu 24.04 (AWS EC2).
# Se ejecuta dentro de la máquina virtual, desde la carpeta del proyecto:
#   bash aws/instalar-en-ec2.sh
# Es idempotente: se puede volver a ejecutar para aplicar una versión nueva del código.
set -Eeuo pipefail
cd "$(dirname "$0")/.."

# 1. Docker y Docker Compose (solo la primera vez).
if ! command -v docker >/dev/null 2>&1; then
  sudo apt-get update -y
  sudo apt-get install -y docker.io docker-compose-v2
  sudo systemctl enable --now docker
fi

# 2. IP pública de la instancia (servicio de metadatos de EC2, IMDSv2).
token="$(curl -fsS -X PUT http://169.254.169.254/latest/api/token \
  -H 'X-aws-ec2-metadata-token-ttl-seconds: 60')"
ip="$(curl -fsS -H "X-aws-ec2-metadata-token: $token" \
  http://169.254.169.254/latest/meta-data/public-ipv4)"
if [[ ! "$ip" =~ ^([0-9]{1,3}\.){3}[0-9]{1,3}$ ]]; then
  echo "No se pudo obtener la IP pública de la instancia." >&2
  exit 1
fi

# 3. Archivo .env con claves aleatorias propias de este servidor (se crea una sola vez y
#    queda solo con permisos del dueño). sslip.io resuelve el dominio a la IP que lleva en el nombre.
#    Si la IP cambió, se actualizan DOMINIO y PUBLIC_URL.
dominio="${ip//./-}.sslip.io"
if [[ ! -f .env ]]; then
  umask 077
  cat > .env <<ENV
MYSQL_ROOT_PASSWORD=$(openssl rand -base64 33 | tr -d '/+=')
DB_USER=gamer_app
DB_PASSWORD=$(openssl rand -base64 33 | tr -d '/+=')
JWT_SECRET=$(openssl rand -base64 32)
ENV
fi
sed -i -e '/^PUBLIC_URL=/d' -e '/^DOMINIO=/d' .env
printf 'DOMINIO=%s\nPUBLIC_URL=https://%s\n' "$dominio" "$dominio" >> .env
chmod 600 .env

# 4. Construir las imágenes y levantar los contenedores.
sudo docker compose -f docker-compose.aws.yml up -d --build

# 5. Esperar a que el sitio responda con un certificado válido.
for _ in $(seq 1 60); do
  if curl -fsS -o /dev/null --resolve "$dominio:443:127.0.0.1" "https://$dominio/eventos" 2>/dev/null; then
    echo "Gamer Events publicado en: https://$dominio/eventos"
    exit 0
  fi
  sleep 5
done
echo "El sitio no respondió a tiempo. Revisar: sudo docker compose -f docker-compose.aws.yml logs" >&2
exit 1
