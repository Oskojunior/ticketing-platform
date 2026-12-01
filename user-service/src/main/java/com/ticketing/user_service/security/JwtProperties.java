package com.ticketing.user_service.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("security.jwt")
public record JwtProperties(String secret, Duration ttl, String issuer) {

	public JwtProperties {
		// Fail fast at startup: HS256 needs a key of at least 256 bits
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalArgumentException("security.jwt.secret must be at least 32 bytes long");
		}
	}

}
