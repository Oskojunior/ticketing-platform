package com.ticketing.event_service.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ticketing.event_service.TestcontainersConfiguration;

import jakarta.persistence.EntityManager;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class TicketTypeRepositoryTest {

	@Autowired
	private EventRepository events;

	@Autowired
	private TicketTypeRepository ticketTypes;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID eventId;

	@BeforeEach
	void createEvent() {
		Instant now = Instant.parse("2027-01-01T12:00:00Z");
		eventId = events.saveAndFlush(new Event(UUID.randomUUID(), "Concert", null, "Arena", now.plusSeconds(86400), now)).getId();
	}

	@Test
	void editingNameAndPriceNeverOverwritesStockChangedBySql() {
		TicketType standard = ticketTypes.saveAndFlush(new TicketType(eventId, "Standard", new BigDecimal("150.00"), 100));

		jdbc.update("UPDATE ticket_types SET available = available - 3 WHERE id = ?", standard.getId());

		standard.update("Standard (early bird)", new BigDecimal("120.00"));
		ticketTypes.saveAndFlush(standard);
		entityManager.clear();

		TicketType reloaded = ticketTypes.findById(standard.getId()).orElseThrow();
		assertThat(reloaded.getName()).isEqualTo("Standard (early bird)");
		assertThat(reloaded.getAvailable()).isEqualTo(97);
	}

	@Test
	void detectsSalesForEvent() {
		TicketType vip = ticketTypes.saveAndFlush(new TicketType(eventId, "VIP", new BigDecimal("400.00"), 10));
		assertThat(ticketTypes.anySoldForEvent(eventId)).isFalse();

		jdbc.update("UPDATE ticket_types SET available = available - 1 WHERE id = ?", vip.getId());

		assertThat(ticketTypes.anySoldForEvent(eventId)).isTrue();
	}

	@Test
	void listsTicketTypesFromCheapest() {
		ticketTypes.save(new TicketType(eventId, "VIP", new BigDecimal("400.00"), 10));
		ticketTypes.save(new TicketType(eventId, "Standard", new BigDecimal("150.00"), 100));
		ticketTypes.flush();

		assertThat(ticketTypes.findByEventIdOrderByPriceAscNameAsc(eventId))
				.extracting(TicketType::getName).containsExactly("Standard", "VIP");
	}

}
