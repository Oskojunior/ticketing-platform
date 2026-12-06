package com.ticketing.event_service.application;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ticketing.event_service.domain.Event;
import com.ticketing.event_service.domain.EventRepository;
import com.ticketing.event_service.domain.TicketTypeRepository;

@Service
@Transactional(readOnly = true)
public class EventQueryService {

	// id as a tie-breaker keeps the order stable, so pages never skip or repeat events
	private static final Sort UPCOMING_ORDER = Sort.by("startsAt", "id");

	private final EventRepository events;
	private final TicketTypeRepository ticketTypes;
	private final Clock clock;

	public EventQueryService(EventRepository events, TicketTypeRepository ticketTypes, Clock clock) {
		this.events = events;
		this.ticketTypes = ticketTypes;
		this.clock = clock;
	}

	public Page<Event> listUpcoming(int page, int size) {
		return events.findByStartsAtAfter(Instant.now(clock), PageRequest.of(page, size, UPCOMING_ORDER));
	}

	public EventDetails getDetails(UUID eventId) {
		Event event = events.findById(eventId).orElseThrow(() -> new EventNotFoundException(eventId));
		return new EventDetails(event, ticketTypes.findByEventIdOrderByPriceAscNameAsc(eventId));
	}

}
