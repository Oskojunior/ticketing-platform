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
import org.springframework.data.domain.Limit;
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

	private static final int EXPIRY_BATCH_SIZE = 100;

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

	public Reservation get(UUID id) {
		return reservations.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
	}

	public Reservation confirm(UUID id) {
		return tx.execute(status -> {
			if (reservations.confirmIfHeld(id, Instant.now(clock)) == 0) {
				Reservation current = get(id);
				switch (current.getStatus()) {
					case CONFIRMED -> { } // repeated confirm, same answer
					case RELEASED -> throw new ReservationNotHeldException(id, "was released");
					case HELD -> throw new ReservationNotHeldException(id, "has expired");
				}
			}
			return get(id);
		});
	}

	// Idempotent: only the call that flips the status returns the stock
	public void release(UUID id) {
		tx.executeWithoutResult(status -> {
			Reservation reservation = get(id);
			if (reservations.releaseIfActive(id) == 1) {
				returnStock(reservation);
			}
		});
	}

	// Each hold gets its own short transaction, so one failure does not undo the whole batch
	public int releaseExpired(Instant now) {
		int released = 0;
		List<UUID> batch;
		do {
			batch = reservations.findExpiredHeldIds(now, Limit.of(EXPIRY_BATCH_SIZE));
			for (UUID id : batch) {
				if (expire(id, now)) {
					released++;
				}
			}
		}
		while (batch.size() == EXPIRY_BATCH_SIZE);
		return released;
	}

	// Races with confirm: both are conditional updates on the same row, so exactly one of them matches
	public boolean expire(UUID id, Instant now) {
		return tx.execute(status -> {
			Reservation reservation = get(id);
			if (reservations.expireIfHeld(id, now) == 0) {
				return false;
			}
			returnStock(reservation);
			return true;
		});
	}

	private void returnStock(Reservation reservation) {
		// Sorted in Java, not by the database: Postgres orders UUIDs differently than UUID.compareTo
		for (ReservationItem item : Reservation.sortedByTicketType(reservation.getItems())) {
			ticketTypes.returnStock(item.ticketTypeId(), item.quantity());
		}
	}

	private static ReservationResult replay(Reservation existing, List<ReservationItem> items) {
		if (!existing.hasSameItemsAs(items)) {
			throw new ReservationIdConflictException(existing.getId());
		}
		return new ReservationResult(existing, false);
	}

}
