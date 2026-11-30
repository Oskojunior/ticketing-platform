package com.ticketing.notification_service.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(HelloController.class)
class HelloControllerTest {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void helloReturnsServiceName() {
		assertThat(mvc.get().uri("/hello"))
				.hasStatusOk()
				.hasBodyTextEqualTo("Hello from notification-service");
	}

}
