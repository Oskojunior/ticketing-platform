package com.ticketing.event_service.application;

public class DuplicateTicketTypeException extends RuntimeException {

	public DuplicateTicketTypeException() {
		super("This event already has a ticket type with that name");
	}

}
