package com.ticketing.event_service.application;

import java.util.UUID;

public class ReservationIdConflictException extends RuntimeException {

	public ReservationIdConflictException(UUID id) {
		super("Reservation " + id + " already exists with different items");
	}

}
