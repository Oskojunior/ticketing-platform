package com.ticketing.event_service.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.ticketing.event_service.TestcontainersConfiguration;
import com.ticketing.event_service.domain.Event;
import com.ticketing.event_service.domain.EventRepository;
import com.ticketing.event_service.domain.ReservationItem;
import com.ticketing.event_service.domain.ReservationRepository;
import com.ticketing.event_service.domain.ReservationStatus;
import com.ticketing.event_service.domain.TicketType;
import com.ticketing.event_service.domain.TicketTypeRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReservationServiceTest {

	@Autowired
	private ReservationService service;

	@Autowired
	private ReservationRepository reservations;

	@Autowired
	private EventRepository events;

	@Autowired
	private TicketTypeRepository ticketTypes;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID eventId;

	@BeforeEach
	void setUp() {
		jdbc.execute("TRUNCATE reservations, events CASCADE");
		Instant now = Instant.now();
		eventId = events.save(new Event(UUID.randomUUID(), "Concert", null, "Arena", now.plus(30, ChronoUnit.DAYS), now)).getId();
	}

	@Test
	void fiftyBuyersCompeteForTheLastTenTickets() throws Exception {
		UUID ticketTypeId = ticketType(10);

		List<Outcome> outcomes = runConcurrently(50, () -> {
			try {
				service.reserve(UUID.randomUUID(), UUID.randomUUID(), List.of(new ReservationItem(ticketTypeId, 1)));
				return Outcome.RESERVED;
			}
			catch (NotEnoughTicketsException e) {
				return Outcome.SOLD_OUT;
			}
		});

		assertThat(outcomes).filteredOn(o -> o == Outcome.RESERVED).hasSize(10);
		assertThat(outcomes).filteredOn(o -> o == Outcome.SOLD_OUT).hasSize(40);
		assertThat(available(ticketTypeId)).isZero();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM reservations", Integer.class)).isEqualTo(10);
	}

	@Test
	void reservationIsAllOrNothingAcrossTicketTypes() {
		UUID standard = ticketType(10);
		UUID vip = ticketType(1);

		assertThatThrownBy(() -> service.reserve(UUID.randomUUID(), UUID.randomUUID(),
				List.of(new ReservationItem(standard, 2), new ReservationItem(vip, 2))))
				.isInstanceOf(NotEnoughTicketsException.class);

		assertThat(available(standard)).isEqualTo(10);
		assertThat(available(vip)).isEqualTo(1);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM reservations", Integer.class)).isZero();
	}

	@Test
	void unknownTicketTypeIsNotFound() {
		assertThatThrownBy(() -> service.reserve(UUID.randomUUID(), UUID.randomUUID(),
				List.of(new ReservationItem(UUID.randomUUID(), 1))))
				.isInstanceOf(TicketTypeNotFoundException.class);
	}

	@Test
	void retryWithTheSameIdHoldsStockOnce() {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = UUID.randomUUID();
		List<ReservationItem> items = List.of(new ReservationItem(ticketTypeId, 3));

		ReservationResult first = service.reserve(reservationId, UUID.randomUUID(), items);
		ReservationResult retry = service.reserve(reservationId, UUID.randomUUID(), items);

		assertThat(first.created()).isTrue();
		assertThat(retry.created()).isFalse();
		assertThat(retry.reservation().getExpiresAt()).isEqualTo(first.reservation().getExpiresAt());
		assertThat(available(ticketTypeId)).isEqualTo(7);
	}

	@Test
	void concurrentRetriesWithTheSameIdHoldStockOnce() throws Exception {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = UUID.randomUUID();
		List<ReservationItem> items = List.of(new ReservationItem(ticketTypeId, 3));

		List<Boolean> created = runConcurrently(10,
				() -> service.reserve(reservationId, UUID.randomUUID(), items).created());

		assertThat(created).containsOnlyOnce(true);
		assertThat(available(ticketTypeId)).isEqualTo(7);
	}

	@Test
	void sameIdWithDifferentItemsIsRejected() {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = UUID.randomUUID();
		service.reserve(reservationId, UUID.randomUUID(), List.of(new ReservationItem(ticketTypeId, 1)));

		assertThatThrownBy(() -> service.reserve(reservationId, UUID.randomUUID(), List.of(new ReservationItem(ticketTypeId, 2))))
				.isInstanceOf(ReservationIdConflictException.class);
		assertThat(available(ticketTypeId)).isEqualTo(9);
	}

	@Test
	void duplicateTicketTypeInOneRequestIsInvalid() {
		UUID ticketTypeId = ticketType(10);

		assertThatThrownBy(() -> service.reserve(UUID.randomUUID(), UUID.randomUUID(),
				List.of(new ReservationItem(ticketTypeId, 1), new ReservationItem(ticketTypeId, 1))))
				.isInstanceOf(InvalidReservationException.class);
	}

	@Test
	void confirmIsIdempotent() {
		UUID reservationId = reserve(ticketType(10), 2);

		assertThat(service.confirm(reservationId).getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
		assertThat(service.confirm(reservationId).getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
	}

	@Test
	void releaseReturnsStockOnlyOnce() {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = reserve(ticketTypeId, 4);

		service.release(reservationId);
		service.release(reservationId);

		assertThat(available(ticketTypeId)).isEqualTo(10);
		assertThat(service.get(reservationId).getStatus()).isEqualTo(ReservationStatus.RELEASED);
	}

	@Test
	void releasedReservationCannotBeConfirmed() {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = reserve(ticketTypeId, 1);
		service.release(reservationId);

		assertThatThrownBy(() -> service.confirm(reservationId))
				.isInstanceOf(ReservationNotHeldException.class)
				.hasMessageContaining("released");
		assertThat(available(ticketTypeId)).isEqualTo(10);
	}

	@Test
	void releasingAConfirmedReservationReturnsStock() {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = reserve(ticketTypeId, 3);
		service.confirm(reservationId);

		service.release(reservationId);

		assertThat(available(ticketTypeId)).isEqualTo(10);
	}

	@Test
	void expiredHoldReturnsStock() {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = reserve(ticketTypeId, 4);

		assertThat(service.releaseExpired(Instant.now().plus(5, ChronoUnit.MINUTES))).isZero();
		assertThat(available(ticketTypeId)).isEqualTo(6);

		assertThat(service.releaseExpired(Instant.now().plus(11, ChronoUnit.MINUTES))).isEqualTo(1);
		assertThat(available(ticketTypeId)).isEqualTo(10);
		assertThat(service.get(reservationId).getStatus()).isEqualTo(ReservationStatus.RELEASED);
		assertThatThrownBy(() -> service.confirm(reservationId)).isInstanceOf(ReservationNotHeldException.class);
	}

	@Test
	void confirmedHoldIsNeverExpired() {
		UUID ticketTypeId = ticketType(10);
		UUID reservationId = reserve(ticketTypeId, 4);
		service.confirm(reservationId);

		assertThat(service.releaseExpired(Instant.now().plus(1, ChronoUnit.HOURS))).isZero();
		assertThat(available(ticketTypeId)).isEqualTo(6);
	}

	@Test
	@Transactional
	void holdPastExpiryCannotBeConfirmedEvenBeforeTheJobRuns() {
		UUID reservationId = reserve(ticketType(10), 1);

		assertThat(reservations.confirmIfHeld(reservationId, Instant.now().plus(11, ChronoUnit.MINUTES))).isZero();
	}

	@Test
	void confirmAndExpireRaceHasExactlyOneWinner() throws Exception {
		UUID ticketTypeId = ticketType(100);
		Instant afterExpiry = Instant.now().plus(1, ChronoUnit.HOURS);
		int rounds = 30;
		int confirmedRounds = 0;

		for (int round = 0; round < rounds; round++) {
			UUID reservationId = reserve(ticketTypeId, 1);

			List<Boolean> won = runConcurrently(List.of(
					() -> {
						try {
							service.confirm(reservationId);
							return true;
						}
						catch (ReservationNotHeldException e) {
							return false;
						}
					},
					() -> service.expire(reservationId, afterExpiry)));

			assertThat(won).as("round %d", round).containsOnlyOnce(true);
			ReservationStatus expected = won.get(0) ? ReservationStatus.CONFIRMED : ReservationStatus.RELEASED;
			assertThat(service.get(reservationId).getStatus()).isEqualTo(expected);
			if (won.get(0)) {
				confirmedRounds++;
			}
		}

		assertThat(available(ticketTypeId)).isEqualTo(100 - confirmedRounds);
	}

	private UUID reserve(UUID ticketTypeId, int quantity) {
		UUID reservationId = UUID.randomUUID();
		service.reserve(reservationId, UUID.randomUUID(), List.of(new ReservationItem(ticketTypeId, quantity)));
		return reservationId;
	}

	private enum Outcome { RESERVED, SOLD_OUT }

	// All tasks wait on one latch, so they hit the database at the same moment
	private static <T> List<T> runConcurrently(int threads, Callable<T> task) throws InterruptedException, ExecutionException {
		return runConcurrently(Collections.nCopies(threads, task));
	}

	private static <T> List<T> runConcurrently(List<Callable<T>> tasks) throws InterruptedException, ExecutionException {
		CountDownLatch start = new CountDownLatch(1);
		try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
			List<Future<T>> futures = new ArrayList<>();
			for (Callable<T> task : tasks) {
				futures.add(executor.submit(() -> {
					start.await();
					return task.call();
				}));
			}
			start.countDown();
			List<T> results = new ArrayList<>();
			for (Future<T> future : futures) {
				results.add(future.get());
			}
			return results;
		}
	}

	private UUID ticketType(int quantity) {
		String name = "Type " + UUID.randomUUID();
		return ticketTypes.save(new TicketType(eventId, name, new BigDecimal("100.00"), quantity)).getId();
	}

	private int available(UUID ticketTypeId) {
		return jdbc.queryForObject("SELECT available FROM ticket_types WHERE id = ?", Integer.class, ticketTypeId);
	}

}
