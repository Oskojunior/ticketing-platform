package com.ticketing.user_service.application;

import java.time.Clock;
import java.time.Instant;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ticketing.user_service.domain.Role;
import com.ticketing.user_service.domain.User;
import com.ticketing.user_service.domain.UserRepository;
import com.ticketing.user_service.security.TokenIssuer;
import com.ticketing.user_service.security.TokenIssuer.IssuedToken;

@Service
public class AuthService {

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final TokenIssuer tokenIssuer;
	private final Clock clock;
	private final String dummyHash;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenIssuer tokenIssuer, Clock clock) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.tokenIssuer = tokenIssuer;
		this.clock = clock;
		this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
	}

	@Transactional(readOnly = true)
	public IssuedToken login(String email, String rawPassword) {
		User user = users.findByEmail(User.normalizeEmail(email)).orElse(null);
		if (user == null) {
			// Same BCrypt cost as a real check, so response time does not reveal unknown emails
			passwordEncoder.matches(rawPassword, dummyHash);
			throw new InvalidCredentialsException();
		}
		if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
			throw new InvalidCredentialsException();
		}
		return tokenIssuer.issue(user);
	}

	@Transactional
	public User register(String email, String rawPassword, Role role) {
		// Not race-safe on its own: the UNIQUE constraint caught below is the real guarantee
		if (users.existsByEmail(User.normalizeEmail(email))) {
			throw new EmailAlreadyTakenException();
		}
		User user = new User(email, passwordEncoder.encode(rawPassword), role, Instant.now(clock));
		try {
			return users.saveAndFlush(user);
		}
		catch (DataIntegrityViolationException e) {
			throw new EmailAlreadyTakenException();
		}
	}

}
