package com.lookerservice.platform.security.internal.config;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Decides who may reach a path, so modules only pick the right prefix:
 * <ul>
 * <li>{@code /api/public/**} is open to everyone</li>
 * <li>{@code /api/admin/**} is for staff; add {@code @PreAuthorize("hasAuthority('...')")} for the permission</li>
 * <li>{@code /api/**} is for signed-in users</li>
 * </ul>
 * Everything else is closed. A user token never opens an admin path, and a staff token never acts as a user.
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfiguration {

	@Bean
	SecurityFilterChain api(HttpSecurity http, TokenAuthentication tokenAuthentication,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
		// Hand these to the common error format instead of Spring Security's empty responses.
		AuthenticationEntryPoint notSignedIn = (request, response, ex) -> errors.resolveException(request, response, null, ex);
		AccessDeniedHandler notAllowed = (request, response, ex) -> errors.resolveException(request, response, null, ex);
		return http
				.csrf(csrf -> csrf.disable()) // tokens are sent in a header, never in a cookie
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(requests -> requests
						.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
						.requestMatchers("/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
						.requestMatchers("/api/public/**").permitAll()
						.requestMatchers("/api/admin/**").hasRole("STAFF")
						.requestMatchers("/api/**").hasRole("USER")
						.anyRequest().denyAll())
				.oauth2ResourceServer(server -> server
						.jwt(jwt -> jwt.jwtAuthenticationConverter(tokenAuthentication))
						.authenticationEntryPoint(notSignedIn)
						.accessDeniedHandler(notAllowed))
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint(notSignedIn)
						.accessDeniedHandler(notAllowed))
				.build();
	}

}
