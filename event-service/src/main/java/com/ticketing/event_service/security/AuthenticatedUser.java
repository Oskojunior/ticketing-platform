package com.ticketing.event_service.security;

import java.util.UUID;

public record AuthenticatedUser(UUID id, String role) {
}
