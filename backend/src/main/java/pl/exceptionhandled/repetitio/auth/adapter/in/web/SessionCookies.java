package pl.exceptionhandled.repetitio.auth.adapter.in.web;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.configuration.WebSecurityProperties;

@Component
public class SessionCookies {
    private final WebSecurityProperties properties;
    private final Clock clock;

    public SessionCookies(WebSecurityProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void set(HttpServletResponse response, String token, Instant expiresAt) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(token)
                .maxAge(Duration.between(clock.instant(), expiresAt)).build().toString());
    }

    public void clear(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie("").maxAge(0).build().toString());
    }

    private ResponseCookie.ResponseCookieBuilder cookie(String token) {
        return ResponseCookie.from("refresh_token", token).httpOnly(true).secure(properties.secureCookies())
                .sameSite("Strict").path("/api/v1/auth");
    }
}
