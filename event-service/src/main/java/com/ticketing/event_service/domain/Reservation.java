package com.ticketing.event_service.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "reservations")
public class Reservation implements Persistable<UUID> {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	// Changed only by conditional UPDATEs in ReservationRepository, never by dirty checking
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private ReservationStatus status;

	@Column(name = "expires_at", nullable = false, updatable = false)
	private Instant expiresAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "reservation_items", joinColumns = @JoinColumn(name = "reservation_id"))
	private List<ReservationItem> items = new ArrayList<>();

	// The id comes from the client, so Spring Data would treat the entity as existing and merge it;
	// a merge can silently turn a duplicate insert into an update
	@Transient
	private boolean isNew = true;

	protected Reservation() {
	}

	public Reservation(UUID id, UUID userId, List<ReservationItem> items, Instant createdAt, Instant expiresAt) {
		this.id = id;
		this.userId = userId;
		this.items = new ArrayList<>(sortedByTicketType(items));
		this.status = ReservationStatus.HELD;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
	}

	// Rows are always locked in the same order, so two reservations cannot deadlock on each other's ticket types
	public static List<ReservationItem> sortedByTicketType(List<ReservationItem> items) {
		return items.stream().sorted(Comparator.comparing(ReservationItem::ticketTypeId)).toList();
	}

	public boolean hasSameItemsAs(List<ReservationItem> other) {
		return new HashSet<>(items).equals(new HashSet<>(other));
	}

	@PostLoad
	@PostPersist
	void markNotNew() {
		this.isNew = false;
	}

	@Override
	public boolean isNew() {
		return isNew;
	}

	@Override
	public UUID getId() {
		return id;
	}

	public UUID getUserId() {
		return userId;
	}

	public ReservationStatus getStatus() {
		return status;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public List<ReservationItem> getItems() {
		return List.copyOf(items);
	}

}
