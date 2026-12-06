package com.ticketing.event_service.web;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ticketing.event_service.application.EventCommandService;
import com.ticketing.event_service.application.EventQueryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/events")
public class OrganizerEventController {

	private final EventCommandService commands;
	private final EventQueryService queries;

	public OrganizerEventController(EventCommandService commands, EventQueryService queries) {
		this.commands = commands;
		this.queries = queries;
	}

	@PostMapping
	public ResponseEntity<EventDetailsResponse> create(CurrentUser user, @Valid @RequestBody EventRequest request) {
		user.requireOrganizer();
		var event = commands.create(user.id(), request.name(), request.description(), request.venue(), request.startsAt());
		return ResponseEntity.created(URI.create("/events/" + event.getId()))
				.body(EventDetailsResponse.from(queries.getDetails(event.getId())));
	}

	@PutMapping("/{id}")
	public EventDetailsResponse update(CurrentUser user, @PathVariable UUID id,
			@Valid @RequestBody UpdateEventRequest request) {
		user.requireOrganizer();
		commands.update(id, user.id(), request.version(),
				request.name(), request.description(), request.venue(), request.startsAt());
		return EventDetailsResponse.from(queries.getDetails(id));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(CurrentUser user, @PathVariable UUID id) {
		user.requireOrganizer();
		commands.delete(id, user.id());
	}

	@PostMapping("/{eventId}/ticket-types")
	public ResponseEntity<TicketTypeResponse> addTicketType(CurrentUser user, @PathVariable UUID eventId,
			@Valid @RequestBody CreateTicketTypeRequest request) {
		user.requireOrganizer();
		var ticketType = commands.addTicketType(eventId, user.id(), request.name(), request.price(), request.totalQuantity());
		return ResponseEntity.created(URI.create("/events/" + eventId))
				.body(TicketTypeResponse.from(ticketType));
	}

	@PutMapping("/{eventId}/ticket-types/{ticketTypeId}")
	public TicketTypeResponse updateTicketType(CurrentUser user, @PathVariable UUID eventId,
			@PathVariable UUID ticketTypeId, @Valid @RequestBody TicketTypeRequest request) {
		user.requireOrganizer();
		return TicketTypeResponse.from(
				commands.updateTicketType(eventId, ticketTypeId, user.id(), request.name(), request.price()));
	}

	@DeleteMapping("/{eventId}/ticket-types/{ticketTypeId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteTicketType(CurrentUser user, @PathVariable UUID eventId, @PathVariable UUID ticketTypeId) {
		user.requireOrganizer();
		commands.deleteTicketType(eventId, ticketTypeId, user.id());
	}

}
