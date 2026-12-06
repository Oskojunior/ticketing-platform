package com.ticketing.event_service.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.ticketing.event_service.application.EventDetails;

public record EventDetailsResponse(UUID id, UUID organizerId, String name, String description, String venue,
		Instant startsAt, long version, List<TicketTypeResponse> ticketTypes) {

	static EventDetailsResponse from(EventDetails details) {
		var event = details.event();
		return new EventDetailsResponse(event.getId(), event.getOrganizerId(), event.getName(),
				event.getDescription(), event.getVenue(), event.getStartsAt(), event.getVersion(),
				details.ticketTypes().stream().map(TicketTypeResponse::from).toList());
	}

}
