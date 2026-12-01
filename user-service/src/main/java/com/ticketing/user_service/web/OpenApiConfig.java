package com.ticketing.user_service.web;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@Configuration
@OpenAPIDefinition(info = @Info(title = "user-service API", version = "v1",
		description = "Registration and login. Login returns a JWT access token (HS256, 15 minutes)."))
class OpenApiConfig {
}
