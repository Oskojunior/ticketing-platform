package com.ticketing.event_service.domain;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ticket_types")
public class TicketType {

	@Id
	private UUID id;

	@Column(name = "event_id", nullable = false, updatable = false)
	private UUID eventId;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private BigDecimal price;

	// Stock columns are never written by JPA after insert: reservations change them with atomic SQL,
	// and a stale entity must not overwrite a concurrent sale.
	@Column(name = "total_quantity", nullable = false, updatable = false)
	private int totalQuantity;

	@Column(nullable = false, updatable = false)
	private int available;

	protected TicketType() {
	}

	public TicketType(UUID eventId, String name, BigDecimal price, int totalQuantity) {
		this.id = UUID.randomUUID();
		this.eventId = eventId;
		this.totalQuantity = totalQuantity;
		this.available = totalQuantity;
		update(name, price);
	}

	public void update(String name, BigDecimal price) {
		this.name = name;
		this.price = price;
	}

	public boolean hasSales() {
		return available < totalQuantity;
	}

	public UUID getId() {
		return id;
	}

	public UUID getEventId() {
		return eventId;
	}

	public String getName() {
		return name;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public int getTotalQuantity() {
		return totalQuantity;
	}

	public int getAvailable() {
		return available;
	}

}
