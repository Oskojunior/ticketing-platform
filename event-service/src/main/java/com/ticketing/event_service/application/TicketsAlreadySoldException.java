package com.ticketing.event_service.application;

public class TicketsAlreadySoldException extends RuntimeException {

	public TicketsAlreadySoldException() {
		super("Tickets have already been sold, so it cannot be deleted");
	}

}
