package com.ticketing.event_service.application;

import java.util.UUID;

public class ReservationNotHeldException extends RuntimeException {

	public ReservationNotHeldException(UUID id, String reason) {
		super("Reservation " + id + " " + reason);
	}

}
