#!/bin/bash
# ==============================================================================
# Script de Aprovisionamiento AWS API Gateway (HTTP API v2) con Azure AD JWT
# Asignatura: Desarrollo Cloud Native (CDY2204) - Duoc UC (Sumativa 2)
# ==============================================================================

set -e

# Variables (reemplazar con los valores obtenidos de AWS EC2 y Azure for Students)
API_NAME="TicketFlow-APIGateway-Duoc"
EC2_PUBLIC_IP="${EC2_PUBLIC_IP:-3.80.120.45}"
BACKEND_URL="http://${EC2_PUBLIC_IP}:8080"
AZURE_TENANT_ID="${AZURE_TENANT_ID:-e7d4a211-xxxx-xxxx-xxxx-xxxxxxxxxxxx}"
AZURE_CLIENT_ID="${AZURE_CLIENT_ID:-b5c2e109-xxxx-xxxx-xxxx-xxxxxxxxxxxx}"
AWS_REGION="${AWS_REGION:-us-east-1}"

echo "======================================================================"
echo "CREACION DE AWS API GATEWAY HTTP API SECURITIZADA CON AZURE AD"
echo "======================================================================"
echo "Backend EC2: $BACKEND_URL"
echo "Azure Tenant ID: $AZURE_TENANT_ID"
echo "Azure Client ID: $AZURE_CLIENT_ID"
echo "Region AWS: $AWS_REGION"
echo "======================================================================"

# 1. Crear HTTP API
echo "1. Creando HTTP API en AWS API Gateway..."
API_ID=$(aws apigatewayv2 create-api \
  --name "$API_NAME" \
  --protocol-type HTTP \
  --cors-configuration "AllowOrigins=*,AllowMethods=GET,POST,PUT,DELETE,OPTIONS,AllowHeaders=Authorization,Content-Type,Accept,X-Requested-With" \
  --region "$AWS_REGION" \
  --query "ApiId" \
  --output text)

echo "API Creada con ID: $API_ID"

# 2. Crear JWT Authorizer enlazado a Azure Active Directory
echo "2. Creando JWT Authorizer para Azure AD..."
AUTHORIZER_ID=$(aws apigatewayv2 create-authorizer \
  --api-id "$API_ID" \
  --authorizer-type JWT \
  --identity-source '$request.header.Authorization' \
  --name "AzureAD-JWT-Authorizer" \
  --jwt-configuration "Issuer=https://login.microsoftonline.com/${AZURE_TENANT_ID}/v2.0,Audience=${AZURE_CLIENT_ID}" \
  --region "$AWS_REGION" \
  --query "AuthorizerId" \
  --output text)

echo "Authorizer Creado con ID: $AUTHORIZER_ID"

# 3. Crear Integracion HTTP Proxy hacia el microservicio en EC2
echo "3. Creando Integracion HTTP Proxy hacia EC2..."
INTEGRATION_ID=$(aws apigatewayv2 create-integration \
  --api-id "$API_ID" \
  --integration-type HTTP_PROXY \
  --integration-method ANY \
  --integration-uri "${BACKEND_URL}/{proxy}" \
  --payload-format-version "1.0" \
  --region "$AWS_REGION" \
  --query "IntegrationId" \
  --output text)

echo "Integracion Creada con ID: $INTEGRATION_ID"

# 4. Crear Rutas Protegidas asociadas al Authorizer de Azure AD
echo "4. Creando Rutas Protegidas en API Gateway..."
aws apigatewayv2 create-route \
  --api-id "$API_ID" \
  --route-key "ANY /api/v1/{proxy+}" \
  --target "integrations/${INTEGRATION_ID}" \
  --authorization-type JWT \
  --authorizer-id "$AUTHORIZER_ID" \
  --region "$AWS_REGION"

# 5. Crear Ruta Publica para Healthcheck (/actuator/health)
HEALTH_INT_ID=$(aws apigatewayv2 create-integration \
  --api-id "$API_ID" \
  --integration-type HTTP_PROXY \
  --integration-method GET \
  --integration-uri "${BACKEND_URL}/actuator/health" \
  --payload-format-version "1.0" \
  --region "$AWS_REGION" \
  --query "IntegrationId" \
  --output text)

aws apigatewayv2 create-route \
  --api-id "$API_ID" \
  --route-key "GET /actuator/health" \
  --target "integrations/${HEALTH_INT_ID}" \
  --region "$AWS_REGION"

# 6. Crear Stage por defecto ($default) con auto-deploy activo
echo "5. Creando Stage por defecto con auto-deploy..."
aws apigatewayv2 create-stage \
  --api-id "$API_ID" \
  --stage-name '$default' \
  --auto-deploy \
  --region "$AWS_REGION"

GATEWAY_ENDPOINT="https://${API_ID}.execute-api.${AWS_REGION}.amazonaws.com"
echo "======================================================================"
echo "API GATEWAY CONFIGURADO EXITOSAMENTE"
echo "URL Base de Entrada: $GATEWAY_ENDPOINT"
echo "Prueba sin token: curl -i $GATEWAY_ENDPOINT/api/v1/tickets (Debe retornar 401 Unauthorized)"
echo "Prueba con token: curl -i -H 'Authorization: Bearer <TOKEN>' $GATEWAY_ENDPOINT/api/v1/tickets"
echo "======================================================================"
