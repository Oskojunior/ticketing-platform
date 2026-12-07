package com.ticketing.event_service.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ReservationItem(
		@Column(name = "ticket_type_id", nullable = false) UUID ticketTypeId,
		@Column(nullable = false) int quantity) {
}
