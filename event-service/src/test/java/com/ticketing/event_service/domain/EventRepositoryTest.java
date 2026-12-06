package com.ticketing.event_service.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.ticketing.event_service.TestcontainersConfiguration;

import jakarta.persistence.EntityManager;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class EventRepositoryTest {

	private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
	private static final UUID ORGANIZER = UUID.randomUUID();

	@Autowired
	private EventRepository events;

	@Autowired
	private EntityManager entityManager;

	@Test
	void listsOnlyUpcomingEventsSortedByStartAndPaged() {
		events.save(event("Past", NOW.minus(1, ChronoUnit.DAYS)));
		events.save(event("Third", NOW.plus(3, ChronoUnit.DAYS)));
		events.save(event("First", NOW.plus(1, ChronoUnit.DAYS)));
		events.save(event("Second", NOW.plus(2, ChronoUnit.DAYS)));
		events.flush();

		var sort = Sort.by("startsAt", "id");
		var firstPage = events.findByStartsAtAfter(NOW, PageRequest.of(0, 2, sort));
		var secondPage = events.findByStartsAtAfter(NOW, PageRequest.of(1, 2, sort));

		assertThat(firstPage.getContent()).extracting(Event::getName).containsExactly("First", "Second");
		assertThat(secondPage.getContent()).extracting(Event::getName).containsExactly("Third");
		assertThat(firstPage.getTotalElements()).isEqualTo(3);
	}

	@Test
	void versionGrowsOnEveryUpdate() {
		Event event = events.saveAndFlush(event("Concert", NOW.plus(1, ChronoUnit.DAYS)));
		assertThat(event.getVersion()).isZero();

		event.update("Concert (new date)", null, "Arena", NOW.plus(2, ChronoUnit.DAYS));
		events.saveAndFlush(event);

		assertThat(event.getVersion()).isEqualTo(1);
	}

	@Test
	void staleCopyCannotOverwriteNewerChanges() {
		UUID id = events.saveAndFlush(event("Concert", NOW.plus(1, ChronoUnit.DAYS))).getId();
		entityManager.clear();

		Event staleCopy = events.findById(id).orElseThrow();
		entityManager.detach(staleCopy);

		Event fresh = events.findById(id).orElseThrow();
		fresh.update("Changed in another tab", null, "Arena", fresh.getStartsAt());
		events.saveAndFlush(fresh);

		staleCopy.update("Stale edit", null, "Arena", staleCopy.getStartsAt());
		assertThatThrownBy(() -> events.saveAndFlush(staleCopy))
				.isInstanceOf(ObjectOptimisticLockingFailureException.class);
	}

	private Event event(String name, Instant startsAt) {
		return new Event(ORGANIZER, name, null, "Arena", startsAt, NOW);
	}

}
