package by.vb.diplomaauthservice.config;

import static org.springframework.security.config.Customizer.withDefaults;

import by.vb.diplomaauthservice.dto.AuthUser;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.StandardClaimNames;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Map;

@Configuration
public class SecurityConfig {

	@Bean
	@Order(1)
	SecurityFilterChain authorizationServerSecurityFilterChain(final HttpSecurity http) throws Exception {
		return http
				.oauth2AuthorizationServer(authorizationServer -> {
					http.securityMatcher(authorizationServer.getEndpointsMatcher());
					authorizationServer.oidc(withDefaults());
				})
				.authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
				.oauth2ResourceServer(resourceServer -> resourceServer.jwt(withDefaults()))
				.exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
						new LoginUrlAuthenticationEntryPoint("/login"),
						new MediaTypeRequestMatcher(MediaType.TEXT_HTML)))
				.build();
	}

	@Bean
	@Order(2)
	SecurityFilterChain defaultSecurityFilterChain(final HttpSecurity http,
			final AuthenticationFailureHandler failureHandler) throws Exception {
		return http
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/login", "/register", "/verify", "/resend-verification","/auth.css", "/error", "/actuator/health/**", "/v3/api-docs/**").permitAll()
						.anyRequest().authenticated())
				.formLogin(form -> form.loginPage("/login").failureHandler(failureHandler))
				.build();
	}

	@Bean
	AuthenticationFailureHandler authenticationFailureHandler() {
		final ExceptionMappingAuthenticationFailureHandler failureHandler = new ExceptionMappingAuthenticationFailureHandler();

		failureHandler.setDefaultFailureUrl("/login?error");
		failureHandler.setExceptionMappings(Map.of(DisabledException.class.getName(), "/login?unverified"));

		return failureHandler;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	JWKSource<SecurityContext> jwkSource(@Value("${auth.public-key}") final RSAPublicKey publicKey,
			@Value("${auth.private-key}") final RSAPrivateKey privateKey) throws JOSEException {
		return new ImmutableJWKSet<>(new JWKSet(new RSAKey.Builder(publicKey)
				.privateKey(privateKey)
				.keyIDFromThumbprint()
				.build()));
	}

	@Bean
	OAuth2TokenCustomizer<JwtEncodingContext> tokenCustomizer() {
		return context -> {
			if (context.getPrincipal() == null || !(context.getPrincipal().getPrincipal() instanceof final AuthUser user)) {
				return;
			}

			context.getClaims().subject(String.valueOf(user.getId()));

			if (OidcParameterNames.ID_TOKEN.equals(context.getTokenType().getValue())) {
				context.getClaims().claim(StandardClaimNames.EMAIL, user.getUsername());
			}
		};
	}
}
