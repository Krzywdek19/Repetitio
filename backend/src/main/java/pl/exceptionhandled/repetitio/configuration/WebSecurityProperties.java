package pl.exceptionhandled.repetitio.configuration;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.web-security")
public record WebSecurityProperties(boolean secureCookies, List<String> allowedOrigins) {
    public WebSecurityProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
