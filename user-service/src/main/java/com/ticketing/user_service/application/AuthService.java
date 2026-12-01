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

@Service
public class AuthService {

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final Clock clock;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, Clock clock) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.clock = clock;
	}

	@Transactional
	public User register(String email, String rawPassword, Role role) {
		// Friendly early check. Not a guarantee: two concurrent requests can both pass it.
		if (users.existsByEmail(User.normalizeEmail(email))) {
			throw new EmailAlreadyTakenException();
		}
		User user = new User(email, passwordEncoder.encode(rawPassword), role, Instant.now(clock));
		try {
			// flush now, so a unique-constraint violation surfaces here and not at commit time
			return users.saveAndFlush(user);
		}
		catch (DataIntegrityViolationException e) {
			// The real guarantee: the UNIQUE constraint on users.email
			throw new EmailAlreadyTakenException();
		}
	}

}
