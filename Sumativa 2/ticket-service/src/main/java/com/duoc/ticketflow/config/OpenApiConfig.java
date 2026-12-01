package com.duoc.ticketflow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${app.api-gateway.url:https://api-gateway.execute-api.us-east-1.amazonaws.com}")
    private String apiGatewayUrl;

    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "AzureADBearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("TicketFlow Securitized API - Duoc UC (Sumativa 2)")
                        .version("2.0.0")
                        .description("Microservicio Cloud Native de Gestión de Reservas y Tickets Securitizado con Spring Security y Azure AD (IDaaS).\n\n" +
                                "### Arquitectura de Seguridad:\n" +
                                "- **IDaaS:** Azure Active Directory (Microsoft Entra ID) para emisión de tokens JWT OAuth 2.0.\n" +
                                "- **Perímetro:** AWS API Gateway con JWT Authorizer validando firma criptográfica (JWKS).\n" +
                                "- **Backend:** Spring Security 6 OAuth2 Resource Server protegiendo todos los endpoints de negocio.\n" +
                                "- **Almacenamiento:** Amazon S3 para tickets PDF con código QR.\n" +
                                "- **Despliegue:** Contenedores Docker en AWS EC2.")
                        .contact(new Contact()
                                .name("Víctor Lind - Desarrollo Cloud Native (CDY2204)")
                                .email("victor.lind@duocuc.cl"))
                        .license(new License().name("Apache 2.0").url("https://spring.io/")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Ingrese el token JWT obtenido desde Azure AD (Microsoft Entra ID) o el generador de pruebas local.")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Entorno Local (Directo)"),
                        new Server().url("http://ec2-instance:8080").description("Instancia AWS EC2 (Docker)"),
                        new Server().url(apiGatewayUrl).description("AWS API Gateway (HTTP API Securitizada)")
                ));
    }
}
