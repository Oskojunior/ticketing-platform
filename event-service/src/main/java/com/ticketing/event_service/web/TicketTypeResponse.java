package com.ticketing.event_service.web;

import java.math.BigDecimal;
import java.util.UUID;

import com.ticketing.event_service.domain.TicketType;

public record TicketTypeResponse(UUID id, String name, BigDecimal price, int totalQuantity, int available) {

	static TicketTypeResponse from(TicketType ticketType) {
		return new TicketTypeResponse(ticketType.getId(), ticketType.getName(), ticketType.getPrice(),
				ticketType.getTotalQuantity(), ticketType.getAvailable());
	}

}
