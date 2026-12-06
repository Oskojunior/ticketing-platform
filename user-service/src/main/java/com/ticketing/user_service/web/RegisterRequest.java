package com.ticketing.user_service.web;

import com.ticketing.user_service.domain.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Email @Size(max = 254) String email,
		// BCrypt ignores everything after 72 bytes
		@NotBlank @Size(min = 8, max = 72) String password,
		// MVP simplification: organizers are not verified
		Role role) {

	public Role roleOrDefault() {
		return role == null ? Role.USER : role;
	}

}
