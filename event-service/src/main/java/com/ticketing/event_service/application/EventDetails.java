package com.ticketing.event_service.application;

import java.util.List;

import com.ticketing.event_service.domain.Event;
import com.ticketing.event_service.domain.TicketType;

public record EventDetails(Event event, List<TicketType> ticketTypes) {
}
