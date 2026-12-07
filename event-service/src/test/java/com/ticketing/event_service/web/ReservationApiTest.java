package com.ticketing.event_service.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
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

import com.ticketing.event_service.TestcontainersConfiguration;
import com.ticketing.event_service.domain.Event;
import com.ticketing.event_service.domain.EventRepository;
import com.ticketing.event_service.domain.TicketType;
import com.ticketing.event_service.domain.TicketTypeRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReservationApiTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private EventRepository events;

	@Autowired
	private TicketTypeRepository ticketTypes;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID ticketTypeId;

	@BeforeEach
	void setUp() {
		jdbc.execute("TRUNCATE reservations, events CASCADE");
		Instant now = Instant.now();
		UUID eventId = events.save(new Event(UUID.randomUUID(), "Concert", null, "Arena", now.plus(30, ChronoUnit.DAYS), now)).getId();
		ticketTypeId = ticketTypes.save(new TicketType(eventId, "Standard", new BigDecimal("100.00"), 5)).getId();
	}

	@Test
	void reserveNeedsNoUserHeaders() {
		UUID reservationId = UUID.randomUUID();

		assertThat(reserve(reservationId, 2))
				.hasStatus(HttpStatus.CREATED)
				.hasHeader("Location", "/internal/reservations/" + reservationId)
				.bodyJson()
				.isLenientlyEqualTo("""
						{"id": "%s", "status": "HELD", "items": [{"ticketTypeId": "%s", "quantity": 2}]}"""
						.formatted(reservationId, ticketTypeId));
	}

	@Test
	void retryReturns200WithTheSameHold() {
		UUID reservationId = UUID.randomUUID();
		reserve(reservationId, 2).assertThat().hasStatus(HttpStatus.CREATED);

		assertThat(reserve(reservationId, 2)).hasStatus(HttpStatus.OK);
		assertThat(available()).isEqualTo(3);
	}

	@Test
	void sameIdWithDifferentBodyIs422() {
		UUID reservationId = UUID.randomUUID();
		reserve(reservationId, 2).assertThat().hasStatus(HttpStatus.CREATED);

		assertThat(reserve(reservationId, 3)).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
	}

	@Test
	void notEnoughTicketsIs409() {
		assertThat(reserve(UUID.randomUUID(), 6))
				.hasStatus(HttpStatus.CONFLICT)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
				.bodyJson().extractingPath("$.title").isEqualTo("Not enough tickets");
	}

	@Test
	void invalidQuantityIs400() {
		assertThat(reserve(UUID.randomUUID(), 0)).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void confirmThenReleaseFlow() {
		UUID reservationId = UUID.randomUUID();
		reserve(reservationId, 2).assertThat().hasStatus(HttpStatus.CREATED);

		assertThat(mvc.post().uri("/internal/reservations/{id}/confirm", reservationId))
				.hasStatusOk()
				.bodyJson().extractingPath("$.status").isEqualTo("CONFIRMED");

		assertThat(mvc.post().uri("/internal/reservations/{id}/release", reservationId))
				.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(available()).isEqualTo(5);

		assertThat(mvc.post().uri("/internal/reservations/{id}/confirm", reservationId))
				.hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void unknownReservationIs404() {
		assertThat(mvc.post().uri("/internal/reservations/{id}/confirm", UUID.randomUUID()))
				.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.post().uri("/internal/reservations/{id}/release", UUID.randomUUID()))
				.hasStatus(HttpStatus.NOT_FOUND);
	}

	private MvcTestResult reserve(UUID reservationId, int quantity) {
		return mvc.post().uri("/internal/reservations")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"reservationId": "%s", "userId": "%s", "items": [{"ticketTypeId": "%s", "quantity": %d}]}"""
						.formatted(reservationId, UUID.randomUUID(), ticketTypeId, quantity))
				.exchange();
	}

	private int available() {
		return jdbc.queryForObject("SELECT available FROM ticket_types WHERE id = ?", Integer.class, ticketTypeId);
	}

}
