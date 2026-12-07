package com.ticketing.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.sun.net.httpserver.HttpServer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewaySecurityTest {

	private static final String SECRET = "test-secret-0123456789abcdef-0123456789";
	private static final String ISSUER = "ticketing-user-service";

	private static final AtomicInteger backendHits = new AtomicInteger();
	private static final HttpServer backend = startEchoBackend();

	private final HttpClient http = HttpClient.newHttpClient();

	@LocalServerPort
	private int port;

	@DynamicPropertySource
	static void routeEverythingToTheEchoBackend(DynamicPropertyRegistry registry) {
		String url = "http://localhost:" + backend.getAddress().getPort();
		registry.add("USER_SERVICE_URL", () -> url);
		registry.add("EVENT_SERVICE_URL", () -> url);
		registry.add("ORDER_SERVICE_URL", () -> url);
		registry.add("security.jwt.secret", () -> SECRET);
	}

	@AfterAll
	static void stopBackend() {
		backend.stop(0);
	}

	@BeforeEach
	void resetHits() {
		backendHits.set(0);
	}

	@Test
	void publicEventListPassesWithoutTokenAndPrefixIsStripped() throws Exception {
		HttpResponse<String> response = send(get("/api/events?page=0"));

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).isEqualTo("GET /events userId= role=");
	}

	@Test
	void loginIsPublic() throws Exception {
		HttpResponse<String> response = send(request("/api/auth/login").POST(HttpRequest.BodyPublishers.ofString("{}")));

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).startsWith("POST /auth/login");
	}

	@Test
	void protectedRequestWithoutTokenIs401AndNeverReachesTheService() throws Exception {
		HttpResponse<String> response = send(request("/api/events").POST(HttpRequest.BodyPublishers.ofString("{}")));

		assertThat(response.statusCode()).isEqualTo(401);
		assertThat(response.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(v -> assertThat(v).startsWith("Bearer"));
		assertThat(backendHits).hasValue(0);
	}

	@Test
	void validTokenBecomesIdentityHeaders() throws Exception {
		UUID userId = UUID.randomUUID();

		HttpResponse<String> response = send(request("/api/events")
				.header("Authorization", "Bearer " + token(userId, "ORGANIZER", SECRET, ISSUER, Instant.now().plusSeconds(900)))
				.POST(HttpRequest.BodyPublishers.ofString("{}")));

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).isEqualTo("POST /events userId=" + userId + " role=ORGANIZER");
	}

	@Test
	void forgedIdentityHeadersAreIgnoredWithoutToken() throws Exception {
		HttpResponse<String> response = send(get("/api/events")
				.header("X-User-Id", UUID.randomUUID().toString())
				.header("x-user-role", "ORGANIZER"));

		assertThat(response.body()).isEqualTo("GET /events userId= role=");
	}

	@Test
	void forgedIdentityHeadersAreReplacedByTheTokenIdentity() throws Exception {
		UUID userId = UUID.randomUUID();

		HttpResponse<String> response = send(get("/api/events")
				.header("Authorization", "Bearer " + token(userId, "USER", SECRET, ISSUER, Instant.now().plusSeconds(900)))
				.header("X-User-Id", UUID.randomUUID().toString())
				.header("X-User-Role", "ORGANIZER"));

		assertThat(response.body()).isEqualTo("GET /events userId=" + userId + " role=USER");
	}

	@Test
	void expiredWrongSignatureOrWrongIssuerTokensAre401() throws Exception {
		UUID userId = UUID.randomUUID();
		String expired = token(userId, "USER", SECRET, ISSUER, Instant.now().minusSeconds(120));
		String wrongKey = token(userId, "USER", "another-secret-0123456789abcdef-012345", ISSUER, Instant.now().plusSeconds(900));
		String wrongIssuer = token(userId, "USER", SECRET, "someone-else", Instant.now().plusSeconds(900));

		for (String token : new String[] { expired, wrongKey, wrongIssuer }) {
			HttpResponse<String> response = send(request("/api/orders").header("Authorization", "Bearer " + token).GET());
			assertThat(response.statusCode()).isEqualTo(401);
		}
		assertThat(backendHits).hasValue(0);
	}

	@Test
	void internalEndpointsAreNotReachableThroughTheGateway() throws Exception {
		String token = token(UUID.randomUUID(), "ORGANIZER", SECRET, ISSUER, Instant.now().plusSeconds(900));

		HttpResponse<String> response = send(request("/internal/reservations")
				.header("Authorization", "Bearer " + token)
				.POST(HttpRequest.BodyPublishers.ofString("{}")));

		assertThat(response.statusCode()).isEqualTo(403);
		assertThat(backendHits).hasValue(0);
	}

	@Test
	void corsPreflightAllowsTheFrontendOriginOnly() throws Exception {
		HttpResponse<String> allowed = send(preflight("http://localhost:4200"));
		HttpResponse<String> other = send(preflight("https://evil.example"));

		assertThat(allowed.statusCode()).isEqualTo(200);
		assertThat(allowed.headers().firstValue("Access-Control-Allow-Origin")).hasValue("http://localhost:4200");
		assertThat(other.statusCode()).isEqualTo(403);
		assertThat(backendHits).hasValue(0);
	}

	private HttpRequest.Builder preflight(String origin) {
		return request("/api/events")
				.header("Origin", origin)
				.header("Access-Control-Request-Method", "POST")
				.header("Access-Control-Request-Headers", "authorization,content-type")
				.method("OPTIONS", HttpRequest.BodyPublishers.noBody());
	}

	private HttpRequest.Builder get(String path) {
		return request(path).GET();
	}

	private HttpRequest.Builder request(String path) {
		return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.header("Content-Type", "application/json")
				.timeout(Duration.ofSeconds(10));
	}

	private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
		return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
	}

	private static String token(UUID userId, String role, String secret, String issuer, Instant expiresAt) {
		var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
		var claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.subject(userId.toString())
				.claim("role", role)
				.issuedAt(expiresAt.minusSeconds(900))
				.expiresAt(expiresAt)
				.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
	}

	// Stands in for every downstream service and answers with what it received
	private static HttpServer startEchoBackend() {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
			server.createContext("/", exchange -> {
				backendHits.incrementAndGet();
				var headers = exchange.getRequestHeaders();
				String body = "%s %s userId=%s role=%s".formatted(
						exchange.getRequestMethod(),
						exchange.getRequestURI().getPath(),
						Objects.toString(headers.getFirst("X-User-Id"), ""),
						Objects.toString(headers.getFirst("X-User-Role"), ""));
				byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(200, bytes.length);
				exchange.getResponseBody().write(bytes);
				exchange.close();
			});
			server.start();
			return server;
		}
		catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

}
