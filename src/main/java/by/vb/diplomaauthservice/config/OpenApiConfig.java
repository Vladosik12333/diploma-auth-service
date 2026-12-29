package by.vb.diplomaauthservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {
	@Bean
	public OpenAPI diplomaAuthOpenAPI() {
		return new OpenAPI().info(new Info().title("Diploma Auth Service API")
						.description(
								"Authorization server: sign-in and registration pages. The OAuth 2.1 / OIDC endpoints are described by /.well-known/openid-configuration.")
						.version("v1")
						.contact(new Contact().name("Diploma Auth Service")))
				.servers(List.of(new Server().url("/api/auth")));
	}
}
