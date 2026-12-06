package com.ticketing.event_service.web;

class ForbiddenException extends RuntimeException {

	ForbiddenException(String message) {
		super(message);
	}

}
