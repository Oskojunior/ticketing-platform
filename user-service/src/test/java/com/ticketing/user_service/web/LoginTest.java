package com.ticketing.user_service.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.ticketing.user_service.TestcontainersConfiguration;
import com.ticketing.user_service.domain.UserRepository;
import com.ticketing.user_service.security.JwtProperties;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LoginTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private UserRepository users;

	@Autowired
	private JwtProperties jwtProperties;

	@BeforeEach
	void registerOrganizer() {
		users.deleteAll();
		mvc.post().uri("/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email": "org@example.com", "password": "secret-password", "role": "ORGANIZER"}""")
				.exchange();
	}

	@Test
	void loginReturnsSignedTokenWithUserIdAndRole() throws Exception {
		var result = login("ORG@example.com", "secret-password");

		assertThat(result).hasStatusOk()
				.bodyJson()
				.extractingPath("$.tokenType").isEqualTo("Bearer");

		String token = JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.accessToken");
		Jwt jwt = verify(token);
		String userId = users.findByEmail("org@example.com").orElseThrow().getId().toString();

		assertThat(jwt.getSubject()).isEqualTo(userId);
		assertThat(jwt.getClaimAsString("role")).isEqualTo("ORGANIZER");
		assertThat(jwt.getClaimAsString("iss")).isEqualTo("ticketing-user-service");
		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
	}

	@Test
	void wrongPasswordAndUnknownEmailLookExactlyTheSame() throws Exception {
		var wrongPassword = login("org@example.com", "wrong-password");
		var unknownEmail = login("nobody@example.com", "secret-password");

		assertThat(wrongPassword).hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(unknownEmail).hasStatus(HttpStatus.UNAUTHORIZED);
		// Identical bodies: an attacker cannot tell which emails have accounts
		assertThat(wrongPassword.getResponse().getContentAsString(StandardCharsets.UTF_8))
				.isEqualTo(unknownEmail.getResponse().getContentAsString(StandardCharsets.UTF_8));
	}

	private MvcTestResult login(String email, String password) {
		return mvc.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email": "%s", "password": "%s"}""".formatted(email, password))
				.exchange();
	}

	/** Verifies the signature the same way the gateway will. */
	private Jwt verify(String token) {
		var key = new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build().decode(token);
	}

}
