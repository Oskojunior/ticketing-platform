package com.ticketing.event_service.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "events")
public class Event {

	@Id
	private UUID id;

	@Column(name = "organizer_id", nullable = false, updatable = false)
	private UUID organizerId;

	@Column(nullable = false)
	private String name;

	private String description;

	@Column(nullable = false)
	private String venue;

	@Column(name = "starts_at", nullable = false)
	private Instant startsAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Version
	private long version;

	protected Event() {
	}

	public Event(UUID organizerId, String name, String description, String venue, Instant startsAt, Instant createdAt) {
		this.id = UUID.randomUUID();
		this.organizerId = organizerId;
		this.createdAt = createdAt;
		update(name, description, venue, startsAt);
	}

	public void update(String name, String description, String venue, Instant startsAt) {
		this.name = name;
		this.description = description;
		this.venue = venue;
		this.startsAt = startsAt;
	}

	public boolean isOrganizedBy(UUID userId) {
		return organizerId.equals(userId);
	}

	public UUID getId() {
		return id;
	}

	public UUID getOrganizerId() {
		return organizerId;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getVenue() {
		return venue;
	}

	public Instant getStartsAt() {
		return startsAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public long getVersion() {
		return version;
	}

}
