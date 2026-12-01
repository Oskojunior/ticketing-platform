package com.ticketing.user_service.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.ticketing.user_service.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiDocsTest {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void apiDocsDescribeAuthEndpoints() {
		assertThat(mvc.get().uri("/v3/api-docs"))
				.hasStatusOk()
				.bodyJson()
				.hasPathSatisfying("$.paths['/auth/register'].post", p -> assertThat(p).isNotNull())
				.hasPathSatisfying("$.paths['/auth/login'].post", p -> assertThat(p).isNotNull());
	}

}
