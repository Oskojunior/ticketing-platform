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
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.ticketing.event_service.TestcontainersConfiguration;
import com.ticketing.event_service.domain.Event;
import com.ticketing.event_service.domain.EventRepository;
import com.ticketing.event_service.domain.TicketType;
import com.ticketing.event_service.domain.TicketTypeRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EventQueryApiTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private EventRepository events;

	@Autowired
	private TicketTypeRepository ticketTypes;

	private Event concert;

	@BeforeEach
	void seed() {
		events.deleteAll();
		Instant now = Instant.now();
		UUID organizer = UUID.randomUUID();
		events.save(new Event(organizer, "Last year", null, "Arena", now.minus(365, ChronoUnit.DAYS), now));
		events.save(new Event(organizer, "Theatre", null, "Opera", now.plus(20, ChronoUnit.DAYS), now));
		concert = events.save(new Event(organizer, "Concert", "Live", "Arena", now.plus(10, ChronoUnit.DAYS), now));
		ticketTypes.save(new TicketType(concert.getId(), "VIP", new BigDecimal("400.00"), 10));
		ticketTypes.save(new TicketType(concert.getId(), "Standard", new BigDecimal("150.00"), 100));
	}

	@Test
	void listsUpcomingEventsPaged() {
		assertThat(mvc.get().uri("/events?page=0&size=1"))
				.hasStatusOk()
				.bodyJson()
				.isLenientlyEqualTo("""
						{
						  "content": [{"name": "Concert", "venue": "Arena"}],
						  "page": 0, "size": 1, "totalElements": 2, "totalPages": 2
						}""");
	}

	@Test
	void showsDetailsWithTicketTypesFromCheapest() {
		assertThat(mvc.get().uri("/events/{id}", concert.getId()))
				.hasStatusOk()
				.bodyJson()
				.isLenientlyEqualTo("""
						{
						  "name": "Concert", "description": "Live", "version": 0,
						  "ticketTypes": [
						    {"name": "Standard", "price": 150.00, "totalQuantity": 100, "available": 100},
						    {"name": "VIP", "price": 400.00, "totalQuantity": 10, "available": 10}
						  ]
						}""");
	}

	@Test
	void unknownEventIs404Problem() {
		assertThat(mvc.get().uri("/events/{id}", UUID.randomUUID()))
				.hasStatus(HttpStatus.NOT_FOUND)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
	}

	@Test
	void pageSizeIsCapped() {
		assertThat(mvc.get().uri("/events?size=500"))
				.hasStatus(HttpStatus.BAD_REQUEST)
				.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
	}

}
