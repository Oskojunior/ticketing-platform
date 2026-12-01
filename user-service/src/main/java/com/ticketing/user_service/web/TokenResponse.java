package com.ticketing.user_service.web;

import com.ticketing.user_service.security.TokenIssuer.IssuedToken;

/** Shape follows the OAuth 2 token response convention, so clients find familiar field names. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

	static TokenResponse from(IssuedToken token) {
		return new TokenResponse(token.value(), "Bearer", token.expiresInSeconds());
	}

}
