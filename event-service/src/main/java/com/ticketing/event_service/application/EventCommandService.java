package com.ticketing.event_service.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ticketing.event_service.domain.Event;
import com.ticketing.event_service.domain.EventRepository;
import com.ticketing.event_service.domain.TicketType;
import com.ticketing.event_service.domain.TicketTypeRepository;

@Service
@Transactional
public class EventCommandService {

	private final EventRepository events;
	private final TicketTypeRepository ticketTypes;
	private final Clock clock;

	public EventCommandService(EventRepository events, TicketTypeRepository ticketTypes, Clock clock) {
		this.events = events;
		this.ticketTypes = ticketTypes;
		this.clock = clock;
	}

	public Event create(UUID organizerId, String name, String description, String venue, Instant startsAt) {
		return events.save(new Event(organizerId, name, description, venue, startsAt, Instant.now(clock)));
	}

	public Event update(UUID eventId, UUID userId, long expectedVersion,
			String name, String description, String venue, Instant startsAt) {
		Event event = ownedEvent(eventId, userId);
		// @Version alone compares with the version Hibernate just loaded, not the one the client saw
		if (event.getVersion() != expectedVersion) {
			throw new VersionConflictException();
		}
		event.update(name, description, venue, startsAt);
		return events.saveAndFlush(event);
	}

	public void delete(UUID eventId, UUID userId) {
		Event event = ownedEvent(eventId, userId);
		if (ticketTypes.anySoldForEvent(eventId)) {
			throw new TicketsAlreadySoldException();
		}
		events.delete(event);
	}

	public TicketType addTicketType(UUID eventId, UUID userId, String name, BigDecimal price, int totalQuantity) {
		ownedEvent(eventId, userId);
		try {
			return ticketTypes.saveAndFlush(new TicketType(eventId, name, price, totalQuantity));
		}
		catch (DataIntegrityViolationException e) {
			throw new DuplicateTicketTypeException();
		}
	}

	public TicketType updateTicketType(UUID eventId, UUID ticketTypeId, UUID userId, String name, BigDecimal price) {
		ownedEvent(eventId, userId);
		TicketType ticketType = ticketTypeOf(eventId, ticketTypeId);
		ticketType.update(name, price);
		try {
			return ticketTypes.saveAndFlush(ticketType);
		}
		catch (DataIntegrityViolationException e) {
			throw new DuplicateTicketTypeException();
		}
	}

	public void deleteTicketType(UUID eventId, UUID ticketTypeId, UUID userId) {
		ownedEvent(eventId, userId);
		ticketTypeOf(eventId, ticketTypeId);
		if (ticketTypes.deleteIfNothingSold(ticketTypeId) == 0) {
			throw new TicketsAlreadySoldException();
		}
	}

	private Event ownedEvent(UUID eventId, UUID userId) {
		Event event = events.findById(eventId).orElseThrow(() -> new EventNotFoundException(eventId));
		if (!event.isOrganizedBy(userId)) {
			throw new NotEventOwnerException();
		}
		return event;
	}

	private TicketType ticketTypeOf(UUID eventId, UUID ticketTypeId) {
		return ticketTypes.findById(ticketTypeId)
				.filter(t -> t.getEventId().equals(eventId))
				.orElseThrow(() -> new TicketTypeNotFoundException(ticketTypeId));
	}

}
