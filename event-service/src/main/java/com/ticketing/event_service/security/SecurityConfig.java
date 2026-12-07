package com.ticketing.event_service.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
		return http
				// Stateless API, no cookies: nothing for CSRF to abuse, no session to keep
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				// Created here, not as a @Component: a Filter bean would also be registered in the servlet chain
				.addFilterBefore(new GatewayHeadersAuthenticationFilter(), AnonymousAuthenticationFilter.class)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.GET, "/events", "/events/**").permitAll()
						.requestMatchers("/hello", "/actuator/health/**", "/error").permitAll()
						// Service-to-service only: the gateway does not route /internal, so we rely on the internal network
						.requestMatchers("/internal/**").permitAll()
						.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
						.anyRequest().authenticated())
				// 401/403 rendered by ApiExceptionHandler, so they are ProblemDetail like every other error
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint((request, response, e) -> exceptionResolver.resolveException(request, response, null, e))
						.accessDeniedHandler((request, response, e) -> exceptionResolver.resolveException(request, response, null, e)))
				.build();
	}

	// Users are authenticated by the gateway; this stops Boot from creating a default in-memory user
	@Bean
	UserDetailsService noLocalUsers() {
		return username -> {
			throw new UsernameNotFoundException(username);
		};
	}

}
