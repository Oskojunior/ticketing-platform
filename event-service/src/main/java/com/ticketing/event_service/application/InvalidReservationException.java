package com.ticketing.event_service.application;

public class InvalidReservationException extends RuntimeException {

	public InvalidReservationException(String message) {
		super(message);
	}

}
