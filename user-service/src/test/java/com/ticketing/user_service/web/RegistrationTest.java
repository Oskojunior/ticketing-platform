package com.ticketing.user_service.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.ticketing.user_service.TestcontainersConfiguration;
import com.ticketing.user_service.domain.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RegistrationTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private UserRepository users;

	@BeforeEach
	void cleanDatabase() {
		users.deleteAll();
	}

	@Test
	void registersUserAndStoresOnlyPasswordHash() {
		assertThat(register("""
				{"email": "anna@example.com", "password": "secret-password"}"""))
				.hasStatus(HttpStatus.CREATED)
				.bodyJson()
				.hasPathSatisfying("$.id", id -> assertThat(id).isNotNull())
				.extractingPath("$.role").isEqualTo("USER");

		var stored = users.findByEmail("anna@example.com").orElseThrow();
		assertThat(stored.getPasswordHash()).isNotEqualTo("secret-password").startsWith("$2a$");
	}

	@Test
	void registersOrganizer() {
		assertThat(register("""
				{"email": "org@example.com", "password": "secret-password", "role": "ORGANIZER"}"""))
				.hasStatus(HttpStatus.CREATED)
				.bodyJson()
				.extractingPath("$.role").isEqualTo("ORGANIZER");
	}

	@Test
	void rejectsDuplicateEmailIgnoringCase() {
		// MockMvcTester builds requests lazily: exchange() actually sends this one
		register("""
				{"email": "anna@example.com", "password": "secret-password"}""").exchange();

		assertThat(register("""
				{"email": "ANNA@example.com", "password": "other-password"}"""))
				.hasStatus(HttpStatus.CONFLICT)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson()
				.extractingPath("$.title").isEqualTo("Email already registered");
	}

	@Test
	void rejectsInvalidInput() {
		assertThat(register("""
				{"email": "not-an-email", "password": "short"}"""))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
	}

	private MockMvcTester.MockMvcRequestBuilder register(String json) {
		return mvc.post().uri("/auth/register").contentType(MediaType.APPLICATION_JSON).content(json);
	}

}
