package com.ticketing.event_service.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.ticketing.event_service.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiDocsTest {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void apiDocsDescribeEndpointsAndIdentityHeaders() {
		var docs = mvc.get().uri("/v3/api-docs").exchange();

		assertThat(docs).hasStatusOk()
				.bodyJson()
				.hasPathSatisfying("$.paths['/events'].get", p -> assertThat(p).isNotNull())
				.hasPathSatisfying("$.paths['/events/{id}'].put.security[0].userId", s -> assertThat(s).isNotNull())
				.hasPathSatisfying("$.paths['/events/{id}'].put.security[0].userRole", s -> assertThat(s).isNotNull())
				.doesNotHavePath("$.paths['/events'].get.security");
		assertThat(docs).bodyText().doesNotContain("AuthenticatedUser");
	}

}
