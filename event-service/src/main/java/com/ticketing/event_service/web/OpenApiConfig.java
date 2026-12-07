package com.ticketing.event_service.web;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.ticketing.event_service.security.GatewayHeadersAuthenticationFilter;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.security.SecurityRequirement;

@Configuration
@OpenAPIDefinition(info = @Info(title = "event-service API", version = "v1",
		description = "Events and ticket pools. Organizer endpoints need the X-User-Id and X-User-Role headers, "
				+ "which the gateway sets from the JWT. Use Authorize to set them by hand."))
@SecurityScheme(name = OpenApiConfig.USER_ID_SCHEME, type = SecuritySchemeType.APIKEY,
		in = SecuritySchemeIn.HEADER, paramName = GatewayHeadersAuthenticationFilter.USER_ID_HEADER)
@SecurityScheme(name = OpenApiConfig.USER_ROLE_SCHEME, type = SecuritySchemeType.APIKEY,
		in = SecuritySchemeIn.HEADER, paramName = GatewayHeadersAuthenticationFilter.USER_ROLE_HEADER)
class OpenApiConfig {

	static final String USER_ID_SCHEME = "userId";
	static final String USER_ROLE_SCHEME = "userRole";

	// One requirement listing both schemes means "both headers", two separate ones would mean "either"
	@Bean
	OpenApiCustomizer identityHeadersOnWriteOperations() {
		var bothHeaders = new SecurityRequirement().addList(USER_ID_SCHEME).addList(USER_ROLE_SCHEME);
		return openApi -> openApi.getPaths().forEach((url, path) -> path.readOperationsMap().forEach((method, operation) -> {
			if (method != PathItem.HttpMethod.GET && !url.startsWith("/internal/")) {
				operation.addSecurityItem(bothHeaders);
			}
		}));
	}

}
