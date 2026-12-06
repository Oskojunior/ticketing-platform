package com.ticketing.event_service.web;

import java.util.UUID;

/** The caller, as identified by the gateway in the X-User-Id and X-User-Role headers. */
public record CurrentUser(UUID id, String role) {

	static final String ID_HEADER = "X-User-Id";
	static final String ROLE_HEADER = "X-User-Role";

	void requireOrganizer() {
		if (!"ORGANIZER".equals(role)) {
			throw new ForbiddenException("Only organizers can manage events");
		}
	}

}
