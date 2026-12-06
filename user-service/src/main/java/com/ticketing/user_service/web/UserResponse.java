package com.ticketing.user_service.web;

import java.util.UUID;

import com.ticketing.user_service.domain.Role;
import com.ticketing.user_service.domain.User;

public record UserResponse(UUID id, String email, Role role) {

	static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getRole());
	}

}
