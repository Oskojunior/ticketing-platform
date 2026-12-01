package com.ticketing.user_service.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordConfig {

	@Bean
	PasswordEncoder passwordEncoder() {
		// BCrypt with the default cost factor 10 (2^10 rounds, roughly 50-100 ms per hash).
		// Slow on purpose: makes brute-forcing leaked hashes expensive.
		return new BCryptPasswordEncoder();
	}

}
