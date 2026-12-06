package com.ticketing.event_service.application;

import java.util.UUID;

public class TicketTypeNotFoundException extends RuntimeException {

	public TicketTypeNotFoundException(UUID id) {
		super("Ticket type " + id + " not found in this event");
	}

}
