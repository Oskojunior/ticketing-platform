package com.ticketing.event_service.application;

import java.util.UUID;

public class NotEnoughTicketsException extends RuntimeException {

	public NotEnoughTicketsException(UUID ticketTypeId) {
		super("Not enough tickets left for ticket type " + ticketTypeId);
	}

}
