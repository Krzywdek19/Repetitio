package pl.exceptionhandled.repetitio.configuration;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.password")
public record PasswordProperties(
        @Min(65536) @Max(262144) @DefaultValue("65536") int memory,
        @Min(3) @Max(10) @DefaultValue("3") int iterations,
        @Min(1) @Max(4) @DefaultValue("1") int parallelism,
        @Min(16) @Max(32) @DefaultValue("16") int saltLength,
        @Min(32) @Max(64) @DefaultValue("32") int hashLength,
        @Min(1) @Max(8) @DefaultValue("2") int concurrency) { }
