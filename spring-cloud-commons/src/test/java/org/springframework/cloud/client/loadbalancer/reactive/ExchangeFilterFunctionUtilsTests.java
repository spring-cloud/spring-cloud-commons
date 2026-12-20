/*
 * Copyright 2012-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.cloud.client.loadbalancer.reactive;

import java.net.URI;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.reactive.ClientHttpRequest;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ClientRequest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link ExchangeFilterFunctionUtils}.
 *
 * @author WooSeung Kim
 */
class ExchangeFilterFunctionUtilsTests {

	private final ServiceInstance instance = new DefaultServiceInstance("test-1", "testservice", "localhost", 8080,
			false);

	@Test
	void buildClientRequestKeepsOriginalRequestDetails() {
		Consumer<ClientHttpRequest> httpRequestConsumer = httpRequest -> {
		};
		BodyInserter<String, ? super ClientHttpRequest> body = BodyInserters.fromValue("body");
		ClientRequest request = ClientRequest.create(HttpMethod.POST, URI.create("http://testservice/path?a=b"))
			.header("X-Test", "header")
			.cookie("test", "cookie")
			.attribute("attribute", "value")
			.body(body)
			.httpRequest(httpRequestConsumer)
			.build();

		ClientRequest result = ExchangeFilterFunctionUtils.buildClientRequest(request, instance, "sc-lb-instance-id",
				false, null);

		assertThat(result.url()).isEqualTo(URI.create("http://localhost:8080/path?a=b"));
		assertThat(result.method()).isEqualTo(HttpMethod.POST);
		assertThat(result.headers().get("X-Test")).containsExactly("header");
		assertThat(result.cookies().toSingleValueMap()).containsOnlyKeys("test");
		assertThat(result.attributes()).containsEntry("attribute", "value");
		assertThat(result.body()).isSameAs(body);
		assertThat(result.httpRequest()).isSameAs(httpRequestConsumer);
	}

	@Test
	void buildClientRequestAddsServiceInstanceCookieWhenEnabled() {
		ClientRequest request = ClientRequest.create(HttpMethod.GET, URI.create("http://testservice/path"))
			.cookie("test", "cookie")
			.build();

		ClientRequest result = ExchangeFilterFunctionUtils.buildClientRequest(request, instance, "sc-lb-instance-id",
				true, null);

		assertThat(result.cookies().get("test")).containsExactly("cookie");
		assertThat(result.cookies().get("sc-lb-instance-id")).containsExactly("test-1");
	}

	@Test
	void buildClientRequestDoesNotAddServiceInstanceCookieWhenDisabledOrUnnamed() {
		ClientRequest request = ClientRequest.create(HttpMethod.GET, URI.create("http://testservice/path"))
			.cookie("test", "cookie")
			.build();

		ClientRequest disabled = ExchangeFilterFunctionUtils.buildClientRequest(request, instance, "sc-lb-instance-id",
				false, null);
		ClientRequest unnamed = ExchangeFilterFunctionUtils.buildClientRequest(request, instance, "", true, null);

		assertThat(disabled.cookies().toSingleValueMap()).containsOnlyKeys("test");
		assertThat(unnamed.cookies().toSingleValueMap()).containsOnlyKeys("test");
	}

}
