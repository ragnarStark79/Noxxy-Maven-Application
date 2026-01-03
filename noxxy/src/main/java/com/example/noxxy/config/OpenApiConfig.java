package com.example.noxxy.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger configuration for API documentation.
 * Accessible at /swagger-ui.html when application is running.
 */
@Configuration
@OpenAPIDefinition(info = @Info(title = "Noxxy Notes Management API", version = "1.0.0", description = "RESTful API for managing notes with folders, favorites, reminders, archive, and trash. "
                +
                "Features include JWT authentication, soft delete with 30-day retention, and scheduled cleanup.", contact = @Contact(name = "Noxxy Development Team", email = "dev@noxxy.com")), servers = {
                                @Server(url = "/", description = "Default Server URL"),
                                @Server(url = "http://localhost:8081", description = "Docker Exposed Port"),
                                @Server(url = "http://localhost:8080", description = "Internal Container Port")
                })
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT", description = "JWT authentication. Login to get the token, then use 'Bearer {token}' in the Authorization header.")
public class OpenApiConfig {
}
