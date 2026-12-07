package com.ticketing.event_service.security;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Trusts the identity headers set by the gateway after it verified the JWT.
 * Without valid headers the request stays anonymous and the authorization rules decide.
 */
public class GatewayHeadersAuthenticationFilter extends OncePerRequestFilter {

	public static final String USER_ID_HEADER = "X-User-Id";
	public static final String USER_ROLE_HEADER = "X-User-Role";

	private static final Set<String> ROLES = Set.of("USER", "ORGANIZER");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String id = request.getHeader(USER_ID_HEADER);
		String role = request.getHeader(USER_ROLE_HEADER);
		if (id != null && role != null && ROLES.contains(role)) {
			try {
				var user = new AuthenticatedUser(UUID.fromString(id), role);
				var authentication = UsernamePasswordAuthenticationToken.authenticated(
						user, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
				SecurityContextHolder.getContext().setAuthentication(authentication);
			}
			catch (IllegalArgumentException invalidUuid) {
				// stays anonymous
			}
		}
		chain.doFilter(request, response);
	}

}
