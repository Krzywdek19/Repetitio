package pl.exceptionhandled.repetitio.configuration;

import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {
    @Bean
    OpenAPI api() {
        return new OpenAPI().info(new Info().title("Repetitio API").version("v1")
                .description("Bearer authentication for resources. Fetch /api/v1/auth/csrf and preserve cookies before authentication POSTs. "
                        + "Updates require the current version. Most lists use page=0 and size=20. Planning revisions use an exclusive before cursor."))
                .components(new Components()
                        .addSecuritySchemes("bearer", new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT (ES256)"))
                        .addSecuritySchemes("csrfCookie", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE).name("XSRF-TOKEN"))
                        .addSecuritySchemes("refreshCookie", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE).name("refresh_token"))
                        .addSecuritySchemes("csrf", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER).name("X-XSRF-TOKEN")));
    }

    @Bean
    OpenApiCustomizer securityAndErrors() {
        return api -> {
            var problem = new Schema<>().type("object").addProperty("type", new StringSchema())
                    .addProperty("title", new StringSchema()).addProperty("status", new IntegerSchema())
                    .addProperty("detail", new StringSchema()).addProperty("instance", new StringSchema());
            api.getComponents().addSchemas("ProblemDetail", problem);
            api.getPaths().forEach((path, item) -> item.readOperations().forEach(operation -> {
                boolean publicAuthentication = path.startsWith("/api/v1/auth/") && !path.endsWith("/logout");
                var requirement = new SecurityRequirement();
                if (!publicAuthentication) { requirement.addList("bearer"); }
                if (path.startsWith("/api/v1/auth/") && !path.endsWith("/csrf")) {
                    requirement.addList("csrf").addList("csrfCookie");
                }
                if (path.equals("/api/v1/auth/refresh")) { requirement.addList("refreshCookie"); }
                operation.setSecurity(requirement.isEmpty() ? List.of() : List.of(requirement));
                Map.of("400", "Invalid request", "401", "Authentication failed", "403", "CSRF or access denied",
                        "404", "Resource not found", "409", "State/version conflict", "413", "Body exceeds 256 KiB",
                        "429", "Rate limit exceeded; see Retry-After", "500", "Unexpected failure",
                        "503", "Security controls or infrastructure unavailable")
                        .forEach((status, description) -> operation.getResponses().addApiResponse(status,
                                new ApiResponse().description(description).content(new Content().addMediaType(
                                        "application/problem+json", new MediaType().schema(
                                                new Schema<>().$ref("#/components/schemas/ProblemDetail"))))));
            }));
        };
    }
}
