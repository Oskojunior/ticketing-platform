package com.ticketing.event_service.web;

import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

@Configuration
@OpenAPIDefinition(info = @Info(title = "event-service API", version = "v1",
		description = "Events and ticket pools. Organizer endpoints need the X-User-Id and X-User-Role headers, "
				+ "which the gateway sets from the JWT."))
class OpenApiConfig {

	static {
		SpringDocUtils.getConfig().addRequestWrapperToIgnore(CurrentUser.class);
	}

}
