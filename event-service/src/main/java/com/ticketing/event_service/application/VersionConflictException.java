package com.ticketing.event_service.application;

public class VersionConflictException extends RuntimeException {

	public VersionConflictException() {
		super("The event was changed by someone else. Reload it and try again.");
	}

}
