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

package org.springframework.cloud.loadbalancer.blocking.client;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.client.loadbalancer.NoInstancesAvailableException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Tests that load-balanced blocking HTTP clients report missing service instances with a
 * {@link RestClientException}, with and without retries.
 *
 * @author rcolman6
 */
class NoInstancesAvailableIntegrationTests {

	private static final String RETRY_PREFIX = "spring.cloud.loadbalancer.retry.";

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
		.withUserConfiguration(Config.class);

	@ParameterizedTest
	@ValueSource(strings = { "enabled=false", "enabled=true", "retry-on-all-exceptions=true" })
	void restTemplateThrowsRestClientException(String retryProperty) {
		contextRunner.withPropertyValues(RETRY_PREFIX + retryProperty).run(context -> {
			RestTemplate restTemplate = context.getBean(RestTemplate.class);
			assertNoInstancesReported(() -> restTemplate.getForObject("http://unknownservice/test", String.class));
		});
	}

	@ParameterizedTest
	@ValueSource(strings = { "enabled=false", "enabled=true", "retry-on-all-exceptions=true" })
	void restClientThrowsRestClientException(String retryProperty) {
		contextRunner.withPropertyValues(RETRY_PREFIX + retryProperty).run(context -> {
			RestClient restClient = context.getBean("loadBalancedBuilder", RestClient.Builder.class).build();
			assertNoInstancesReported(
					() -> restClient.get().uri("http://unknownservice/test").retrieve().body(String.class));
		});
	}

	private static void assertNoInstancesReported(ThrowingCallable call) {
		assertThatExceptionOfType(RestClientException.class).isThrownBy(call)
			.withMessage("No instances available for unknownservice")
			.withCauseInstanceOf(NoInstancesAvailableException.class);
	}

	@Configuration(proxyBeanMethods = false)
	@EnableAutoConfiguration
	static class Config {

		@Bean
		@LoadBalanced
		RestTemplate loadBalancedRestTemplate() {
			return new RestTemplate();
		}

		@Bean
		@LoadBalanced
		RestClient.Builder loadBalancedBuilder() {
			return RestClient.builder();
		}

	}

}
