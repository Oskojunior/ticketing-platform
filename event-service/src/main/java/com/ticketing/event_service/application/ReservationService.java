package com.ticketing.event_service.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.ticketing.event_service.domain.Reservation;
import com.ticketing.event_service.domain.ReservationItem;
import com.ticketing.event_service.domain.ReservationRepository;
import com.ticketing.event_service.domain.TicketType;
import com.ticketing.event_service.domain.TicketTypeRepository;

@Service
public class ReservationService {

	private final ReservationRepository reservations;
	private final TicketTypeRepository ticketTypes;
	private final TransactionTemplate tx;
	private final Clock clock;
	private final Duration holdDuration;

	public ReservationService(ReservationRepository reservations, TicketTypeRepository ticketTypes,
			PlatformTransactionManager transactionManager, Clock clock,
			@Value("${reservations.hold-duration:PT10M}") Duration holdDuration) {
		this.reservations = reservations;
		this.ticketTypes = ticketTypes;
		this.tx = new TransactionTemplate(transactionManager);
		this.clock = clock;
		this.holdDuration = holdDuration;
	}

	public ReservationResult reserve(UUID reservationId, UUID userId, List<ReservationItem> items) {
		if (items.stream().map(ReservationItem::ticketTypeId).distinct().count() != items.size()) {
			throw new InvalidReservationException("Each ticket type may appear only once");
		}
		try {
			return tx.execute(status -> reservations.findById(reservationId)
					.map(existing -> replay(existing, items))
					.orElseGet(() -> new ReservationResult(hold(reservationId, userId, items), true)));
		}
		catch (DataIntegrityViolationException e) {
			// A concurrent retry with the same id inserted first; our transaction rolled back, stock untouched
			Reservation existing = reservations.findById(reservationId).orElseThrow(() -> e);
			return replay(existing, items);
		}
	}

	private Reservation hold(UUID reservationId, UUID userId, List<ReservationItem> items) {
		requireTicketTypesExist(items);
		// Postgres keeps microseconds; truncating keeps a replayed response identical to the first one
		Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
		// Inserted first so a duplicate id fails before any stock is touched
		Reservation reservation = reservations.saveAndFlush(
				new Reservation(reservationId, userId, items, now, now.plus(holdDuration)));
		for (ReservationItem item : reservation.getItems()) {
			if (ticketTypes.reserveStock(item.ticketTypeId(), item.quantity()) == 0) {
				// Throwing rolls back the whole transaction, including items already reserved
				throw new NotEnoughTicketsException(item.ticketTypeId());
			}
		}
		return reservation;
	}

	private void requireTicketTypesExist(List<ReservationItem> items) {
		Set<UUID> requested = items.stream().map(ReservationItem::ticketTypeId).collect(Collectors.toSet());
		Set<UUID> found = ticketTypes.findAllById(requested).stream().map(TicketType::getId).collect(Collectors.toSet());
		requested.stream().filter(id -> !found.contains(id)).findFirst().ifPresent(missing -> {
			throw new TicketTypeNotFoundException(missing);
		});
	}

	private static ReservationResult replay(Reservation existing, List<ReservationItem> items) {
		if (!existing.hasSameItemsAs(items)) {
			throw new ReservationIdConflictException(existing.getId());
		}
		return new ReservationResult(existing, false);
	}

}
