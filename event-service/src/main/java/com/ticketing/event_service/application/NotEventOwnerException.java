package com.ticketing.event_service.application;

public class NotEventOwnerException extends RuntimeException {

	public NotEventOwnerException() {
		super("Only the organizer of this event can change it");
	}

}
