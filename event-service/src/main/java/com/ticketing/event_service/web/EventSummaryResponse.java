package com.ticketing.event_service.web;

import java.time.Instant;
import java.util.UUID;

import com.ticketing.event_service.domain.Event;

public record EventSummaryResponse(UUID id, String name, String venue, Instant startsAt) {

	static EventSummaryResponse from(Event event) {
		return new EventSummaryResponse(event.getId(), event.getName(), event.getVenue(), event.getStartsAt());
	}

}
