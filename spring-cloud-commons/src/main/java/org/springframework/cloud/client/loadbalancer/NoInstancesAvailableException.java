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

package org.springframework.cloud.client.loadbalancer;

/**
 * Thrown when a load balancer has no
 * {@link org.springframework.cloud.client.ServiceInstance} available for the requested
 * service. Extends {@link IllegalStateException} so that code that already handles that
 * type when calling a {@link LoadBalancerClient} directly keeps working. Blocking
 * load-balancer interceptors translate it into a
 * {@link org.springframework.web.client.RestClientException}.
 *
 * @author rcolman6
 * @since 5.1.2
 */
public class NoInstancesAvailableException extends IllegalStateException {

	private final String serviceId;

	/**
	 * Creates an exception for the given service.
	 * @param serviceId the ID of the service that has no available instances
	 */
	public NoInstancesAvailableException(String serviceId) {
		super("No instances available for " + serviceId);
		this.serviceId = serviceId;
	}

	/**
	 * Returns the ID of the service that had no available instances.
	 * @return the service ID
	 */
	public String getServiceId() {
		return serviceId;
	}

}
