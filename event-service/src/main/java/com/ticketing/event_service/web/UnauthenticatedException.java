package com.ticketing.event_service.web;

class UnauthenticatedException extends RuntimeException {

	UnauthenticatedException() {
		super("Missing or invalid user identity headers");
	}

}
