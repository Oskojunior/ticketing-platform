package com.ticketing.event_service.application;

import java.util.UUID;

public class EventNotFoundException extends RuntimeException {

	public EventNotFoundException(UUID id) {
		super("Event " + id + " not found");
	}

}
