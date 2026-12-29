package pl.exceptionhandled.repetitio;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {
    @Bean
    org.springframework.test.context.DynamicPropertyRegistrar keyProperties() {
        return registry -> {
            registry.add("app.jwt.private-key-path", () -> TestKeyFiles.PRIVATE_KEY.toString());
            registry.add("app.jwt.public-key-path", () -> TestKeyFiles.PUBLIC_KEY.toString());
            registry.add("app.jwt.key-id", () -> "test-key");
        };
    }

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:17.12"));
	}

	@Bean
	@ServiceConnection(name = "redis")
	GenericContainer<?> redisContainer() {
		return new GenericContainer<>(DockerImageName.parse("redis:7.4.11")).withExposedPorts(6379);
	}

}
