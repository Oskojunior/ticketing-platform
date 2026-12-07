package com.ticketing.gateway.security;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

// Runs for every request, routed or not: client-sent identity headers are always dropped,
// and only a verified JWT can put them back
public class UserIdentityHeadersFilter extends OncePerRequestFilter {

	public static final String USER_ID_HEADER = "X-User-Id";
	public static final String USER_ROLE_HEADER = "X-User-Role";

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Map<String, String> identity = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
			String userId = token.getToken().getSubject();
			String role = token.getToken().getClaimAsString("role");
			if (userId != null && role != null) {
				identity.put(USER_ID_HEADER, userId);
				identity.put(USER_ROLE_HEADER, role);
			}
		}
		chain.doFilter(new IdentityHeadersRequest(request, identity), response);
	}

	private static boolean isIdentityHeader(String name) {
		return USER_ID_HEADER.equalsIgnoreCase(name) || USER_ROLE_HEADER.equalsIgnoreCase(name);
	}

	private static final class IdentityHeadersRequest extends HttpServletRequestWrapper {

		private final Map<String, String> identity;

		IdentityHeadersRequest(HttpServletRequest request, Map<String, String> identity) {
			super(request);
			this.identity = identity;
		}

		@Override
		public String getHeader(String name) {
			return isIdentityHeader(name) ? identity.get(name) : super.getHeader(name);
		}

		@Override
		public Enumeration<String> getHeaders(String name) {
			if (isIdentityHeader(name)) {
				String value = identity.get(name);
				return Collections.enumeration(value == null ? List.of() : List.of(value));
			}
			return super.getHeaders(name);
		}

		@Override
		public Enumeration<String> getHeaderNames() {
			List<String> names = new ArrayList<>();
			for (String name : Collections.list(super.getHeaderNames())) {
				if (!isIdentityHeader(name)) {
					names.add(name);
				}
			}
			names.addAll(identity.keySet());
			return Collections.enumeration(names);
		}

	}

}
