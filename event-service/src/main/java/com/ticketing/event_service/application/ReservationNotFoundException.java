package com.ticketing.event_service.application;

import java.util.UUID;

public class ReservationNotFoundException extends RuntimeException {

	public ReservationNotFoundException(UUID id) {
		super("Reservation " + id + " not found");
	}

}
