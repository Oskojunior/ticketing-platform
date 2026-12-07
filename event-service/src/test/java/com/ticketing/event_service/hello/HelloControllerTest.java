package com.ticketing.event_service.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.ticketing.event_service.security.SecurityConfig;

@WebMvcTest(HelloController.class)
@Import(SecurityConfig.class)
class HelloControllerTest {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void helloReturnsServiceName() {
		assertThat(mvc.get().uri("/hello"))
				.hasStatusOk()
				.hasBodyTextEqualTo("Hello from event-service");
	}

}
