package com.ticketing.user_service.web;

import com.ticketing.user_service.domain.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Email @Size(max = 254) String email,
		// BCrypt only uses the first 72 bytes of a password, so longer ones are rejected up front
		@NotBlank @Size(min = 8, max = 72) String password,
		// Simplification for the MVP: anyone may sign up as ORGANIZER (no verification)
		Role role) {

	public Role roleOrDefault() {
		return role == null ? Role.USER : role;
	}

}
