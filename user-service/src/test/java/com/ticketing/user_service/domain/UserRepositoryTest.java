package com.ticketing.user_service.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.ticketing.user_service.TestcontainersConfiguration;

/** Runs against real Postgres with the real Flyway migrations. */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class UserRepositoryTest {

	@Autowired
	private UserRepository users;

	@Test
	void savesAndFindsUserByNormalizedEmail() {
		users.saveAndFlush(new User("  Anna@Example.COM ", "hash", Role.USER, Instant.now()));

		assertThat(users.findByEmail("anna@example.com"))
				.hasValueSatisfying(u -> assertThat(u.getRole()).isEqualTo(Role.USER));
	}

	@Test
	void rejectsDuplicateEmailAtDatabaseLevel() {
		users.saveAndFlush(new User("bob@example.com", "hash", Role.USER, Instant.now()));

		assertThatThrownBy(() -> users.saveAndFlush(new User("BOB@example.com", "hash", Role.ORGANIZER, Instant.now())))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

}
