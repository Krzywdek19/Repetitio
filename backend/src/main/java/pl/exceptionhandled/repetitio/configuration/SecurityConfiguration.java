package pl.exceptionhandled.repetitio.configuration;

import java.net.URI;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import pl.exceptionhandled.repetitio.auth.adapter.in.web.RevocationFilter;
import pl.exceptionhandled.repetitio.auth.application.port.out.SecurityStore;
import pl.exceptionhandled.repetitio.shared.adapter.in.web.SecurityProblems;

@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityStore store,
            SecurityProblems problems, WebSecurityProperties properties, Environment environment) throws Exception {
        boolean development = environment.matchesProfiles("local", "test") && !environment.matchesProfiles("prod");
        validateWebSettings(properties, development);
        var csrf = new CookieCsrfTokenRepository();
        csrf.setCookieCustomizer(cookie -> cookie.secure(properties.secureCookies()).httpOnly(true).sameSite("Strict"));
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(cache -> cache.disable())
                .formLogin(form -> form.disable()).httpBasic(basic -> basic.disable()).logout(logout -> logout.disable())
                .cors(cors -> cors.configurationSource(corsSource(properties)))
                .csrf(config -> config.csrfTokenRepository(csrf)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .requireCsrfProtectionMatcher(request -> request.getRequestURI().startsWith(request.getContextPath() + "/api/v1/auth/")
                                && !List.of("GET", "HEAD", "OPTIONS").contains(request.getMethod())))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers(HttpMethod.GET, "/actuator/health", "/api/v1/auth/csrf").permitAll();
                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                            "/api/v1/auth/refresh").permitAll();
                    if (development) {
                        authorize.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                    }
                    authorize.requestMatchers("/api/v1/**").authenticated().anyRequest().denyAll();
                })
                .oauth2ResourceServer(resource -> resource.jwt(jwt -> { })
                        .authenticationEntryPoint((request, response, error) ->
                                problems.write(response, 401, "Authentication failed.")))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, error) ->
                                problems.write(response, 401, "Authentication required."))
                        .accessDeniedHandler((request, response, error) ->
                                problems.write(response, 403, "Access denied.")))
                .headers(headers -> headers.addHeaderWriter((request, response) -> {
                    boolean swagger = development && request.getRequestURI()
                            .startsWith(request.getContextPath() + "/swagger-ui/");
                    response.setHeader("Content-Security-Policy", swagger
                            ? "default-src 'self'; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'; object-src 'none'; base-uri 'self'"
                            : "default-src 'none'; frame-ancestors 'none'");
                }))
                .addFilterAfter(new RevocationFilter(store, problems), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    private void validateWebSettings(WebSecurityProperties properties, boolean development) {
        if (!properties.secureCookies() && !development) {
            throw new IllegalArgumentException("Secure cookies are mandatory outside local/test profiles.");
        }
        for (String origin : properties.allowedOrigins()) {
            URI uri = URI.create(origin);
            if (uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || (uri.getPath() != null && !uri.getPath().isEmpty())
                    || !("https".equals(uri.getScheme()) || development && "http".equals(uri.getScheme()))) {
                throw new IllegalArgumentException("CORS origins must be explicit HTTP(S) origins.");
            }
        }
    }

    private UrlBasedCorsConfigurationSource corsSource(WebSecurityProperties properties) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.allowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-XSRF-TOKEN", "Idempotency-Key"));
        cors.setExposedHeaders(List.of("Retry-After"));
        cors.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
