package pl.exceptionhandled.repetitio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RepetitioApplication {

	public static void main(String[] args) {
		SpringApplication.run(RepetitioApplication.class, args);
	}

}
