package com.ticketing.event_service.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.ticketing.event_service.TestcontainersConfiguration;
import com.ticketing.event_service.domain.EventRepository;
import com.ticketing.event_service.security.GatewayHeadersAuthenticationFilter;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrganizerEventApiTest {

	private static final UUID ORGANIZER = UUID.randomUUID();
	private static final UUID OTHER_ORGANIZER = UUID.randomUUID();
	private static final String STARTS_AT = Instant.now().plus(30, ChronoUnit.DAYS).toString();

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private EventRepository events;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void clean() {
		events.deleteAll();
	}

	@Test
	void organizerCreatesEvent() {
		assertThat(createEvent(ORGANIZER, "ORGANIZER"))
				.hasStatus(HttpStatus.CREATED)
				.hasHeader("Location", "/events/" + events.findAll().getFirst().getId())
				.bodyJson()
				.isLenientlyEqualTo("""
						{"name": "Concert", "organizerId": "%s", "version": 0, "ticketTypes": []}""".formatted(ORGANIZER));
	}

	@Test
	void requestWithoutIdentityHeadersIs401() {
		assertThat(mvc.post().uri("/events").contentType(MediaType.APPLICATION_JSON).content(eventJson("Concert")))
				.hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void invalidIdentityHeadersAre401() {
		assertThat(as("not-a-uuid", "ORGANIZER", mvc.post().uri("/events")).content(eventJson("Concert")))
				.hasStatus(HttpStatus.UNAUTHORIZED)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(as(ORGANIZER.toString(), "ADMIN", mvc.post().uri("/events")).content(eventJson("Concert")))
				.hasStatus(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void regularUserCannotCreateEvents() {
		assertThat(createEvent(UUID.randomUUID(), "USER"))
				.hasStatus(HttpStatus.FORBIDDEN)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
	}

	@Test
	void eventInThePastIsRejected() {
		assertThat(as(ORGANIZER, "ORGANIZER", mvc.post().uri("/events")).content("""
				{"name": "Old", "venue": "Arena", "startsAt": "2020-01-01T20:00:00Z"}"""))
				.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void updateWithCurrentVersionSucceedsAndStaleVersionIsRejected() throws Exception {
		String id = createdId(createEvent(ORGANIZER, "ORGANIZER"));

		assertThat(updateEvent(ORGANIZER, id, "Concert (moved)", 0))
				.hasStatusOk()
				.bodyJson()
				.isLenientlyEqualTo("""
						{"name": "Concert (moved)", "version": 1}""");

		assertThat(updateEvent(ORGANIZER, id, "Edit from an old tab", 0))
				.hasStatus(HttpStatus.CONFLICT)
				.bodyJson()
				.extractingPath("$.title").isEqualTo("Version conflict");
	}

	@Test
	void onlyTheOwnerCanChangeAnEvent() throws Exception {
		String id = createdId(createEvent(ORGANIZER, "ORGANIZER"));

		assertThat(updateEvent(OTHER_ORGANIZER, id, "Hijacked", 0)).hasStatus(HttpStatus.FORBIDDEN);
		assertThat(as(OTHER_ORGANIZER, "ORGANIZER", mvc.delete().uri("/events/{id}", id))).hasStatus(HttpStatus.FORBIDDEN);
	}

	@Test
	void ticketTypeNamesAreUniquePerEvent() throws Exception {
		String id = createdId(createEvent(ORGANIZER, "ORGANIZER"));

		assertThat(addTicketType(id, "VIP")).hasStatus(HttpStatus.CREATED);
		assertThat(addTicketType(id, "VIP")).hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void eventAndTicketTypeWithSalesCannotBeDeleted() throws Exception {
		String eventId = createdId(createEvent(ORGANIZER, "ORGANIZER"));
		String ticketTypeId = createdId(addTicketType(eventId, "Standard"));
		jdbc.update("UPDATE ticket_types SET available = available - 1 WHERE id = ?::uuid", ticketTypeId);

		assertThat(as(ORGANIZER, "ORGANIZER", mvc.delete().uri("/events/{e}/ticket-types/{t}", eventId, ticketTypeId)))
				.hasStatus(HttpStatus.CONFLICT);
		assertThat(as(ORGANIZER, "ORGANIZER", mvc.delete().uri("/events/{id}", eventId)))
				.hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void eventWithoutSalesCanBeDeleted() throws Exception {
		String eventId = createdId(createEvent(ORGANIZER, "ORGANIZER"));
		addTicketType(eventId, "Standard");

		assertThat(as(ORGANIZER, "ORGANIZER", mvc.delete().uri("/events/{id}", eventId)))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri("/events/{id}", eventId)).hasStatus(HttpStatus.NOT_FOUND);
	}

	private MvcTestResult createEvent(UUID userId, String role) {
		return as(userId, role, mvc.post().uri("/events")).content(eventJson("Concert")).exchange();
	}

	private MvcTestResult updateEvent(UUID userId, String id, String name, long version) {
		return as(userId, "ORGANIZER", mvc.put().uri("/events/{id}", id)).content("""
				{"name": "%s", "venue": "Arena", "startsAt": "%s", "version": %d}"""
				.formatted(name, STARTS_AT, version)).exchange();
	}

	private MvcTestResult addTicketType(String eventId, String name) {
		return as(ORGANIZER, "ORGANIZER", mvc.post().uri("/events/{id}/ticket-types", eventId)).content("""
				{"name": "%s", "price": 150.00, "totalQuantity": 100}""".formatted(name)).exchange();
	}

	private MockMvcTester.MockMvcRequestBuilder as(UUID userId, String role, MockMvcTester.MockMvcRequestBuilder request) {
		return as(userId.toString(), role, request);
	}

	private MockMvcTester.MockMvcRequestBuilder as(String userId, String role, MockMvcTester.MockMvcRequestBuilder request) {
		return request.header(GatewayHeadersAuthenticationFilter.USER_ID_HEADER, userId)
				.header(GatewayHeadersAuthenticationFilter.USER_ROLE_HEADER, role)
				.contentType(MediaType.APPLICATION_JSON);
	}

	private static String eventJson(String name) {
		return """
				{"name": "%s", "venue": "Arena", "startsAt": "%s"}""".formatted(name, STARTS_AT);
	}

	private static String createdId(MvcTestResult result) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
	}

}
