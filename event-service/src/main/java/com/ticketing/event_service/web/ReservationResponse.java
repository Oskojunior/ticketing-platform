package com.ticketing.event_service.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.ticketing.event_service.domain.Reservation;
import com.ticketing.event_service.domain.ReservationStatus;

public record ReservationResponse(UUID id, UUID userId, ReservationStatus status, Instant expiresAt, List<Item> items) {

	public record Item(UUID ticketTypeId, int quantity) {
	}

	static ReservationResponse from(Reservation reservation) {
		return new ReservationResponse(reservation.getId(), reservation.getUserId(), reservation.getStatus(),
				reservation.getExpiresAt(),
				Reservation.sortedByTicketType(reservation.getItems()).stream()
						.map(item -> new Item(item.ticketTypeId(), item.quantity()))
						.toList());
	}

}
