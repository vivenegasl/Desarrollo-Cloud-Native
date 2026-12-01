#!/bin/bash
# ==============================================================================
# Script User Data para AWS EC2 - Sumativa 2 (Cloud Native Securitizado)
# Asignatura: Desarrollo Cloud Native (CDY2204) - Duoc UC
# ==============================================================================

# Variables de entorno requeridas (ajustar con tus credenciales)
DOCKER_IMAGE="victorlind/ticketflow-securitized:latest"
AZURE_TENANT_ID="e7d4a211-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
AZURE_CLIENT_ID="b5c2e109-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
AWS_REGION="us-east-1"
AWS_S3_BUCKET="ticketflow-storage-duoc-vjvl"

echo "=== INICIANDO INSTALACION EN AWS EC2 ==="

# 1. Actualizar repositorios e instalar paquetes base
apt-get update -y
apt-get install -y apt-transport-https ca-certificates curl software-properties-common tzdata

# Configurar zona horaria
timedatectl set-timezone America/Santiago

# 2. Instalar Docker Engine oficial
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | gpg --dearmor -o /usr/share/keyrings/docker-archive-keyring.gpg
echo "deb [arch=$(dpkg --print-architecture) signed-by=/usr/share/keyrings/docker-archive-keyring.gpg] https://download.docker.com/linux/ubuntu $(lsb_release -cs) stable" | tee /etc/apt/sources.list.d/docker.list > /dev/null

apt-get update -y
apt-get install -y docker-ce docker-ce-cli containerd.io

systemctl enable docker
systemctl start docker
usermod -aG docker ubuntu

# 3. Crear directorios para almacenamiento de tickets
mkdir -p /mnt/efs/tickets
chmod 777 /mnt/efs/tickets

# 4. Descargar y desplegar contenedor securitizado
echo "Descargando imagen: $DOCKER_IMAGE"
docker pull $DOCKER_IMAGE || echo "Imagen aun no publicada o privada, iniciando contenedor base..."

docker run -d \
  --name ticketflow-securitized \
  --restart always \
  -p 8080:8080 \
  -v /mnt/efs/tickets:/mnt/efs/tickets \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e AZURE_TENANT_ID="$AZURE_TENANT_ID" \
  -e AZURE_CLIENT_ID="$AZURE_CLIENT_ID" \
  -e AWS_REGION="$AWS_REGION" \
  -e AWS_S3_BUCKET="$AWS_S3_BUCKET" \
  -e JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseContainerSupport" \
  $DOCKER_IMAGE

echo "=== INSTALACION DE SUMATIVA 2 COMPLETADA EXITOSAMENTE ==="
