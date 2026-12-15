package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "PetSalud API",
                version = "1.0.0",
                description = "API RESTful de Clinica Veterinaria PetSalud con seguridad JWT y enlaces HATEOAS",
                contact = @Contact(
                        name = "Equipo Backend PetSalud",
                        email = "soporte@petsalud.cl"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8080", description = "Servidor local")
        },
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}
