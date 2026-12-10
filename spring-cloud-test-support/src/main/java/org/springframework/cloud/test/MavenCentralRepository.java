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

package org.springframework.cloud.test;

import org.eclipse.aether.repository.RemoteRepository;
import org.eclipse.aether.util.repository.AuthenticationBuilder;

/**
 * On our commercial GitHub runners we cannot reach Maven central.  On these runners
 * we have environment variables setup with a mirror url and credentials to access the
 * mirror.  When those are set we should use them.
 *
 * Creates the remote repository used to resolve class path overrides. Uses the Maven
 * Central mirror when one is configured (via the {@code MAVEN_CENTRAL_MIRROR_URL}
 * environment variable or the {@code maven.central.mirror.url} system property),
 * otherwise Maven Central.
 */
final class MavenCentralRepository {

	private static final String CENTRAL_URL = "https://repo.maven.apache.org/maven2";

	private MavenCentralRepository() {
	}

	static RemoteRepository create() {
		String url = firstNonEmpty(System.getenv("MAVEN_CENTRAL_MIRROR_URL"),
				System.getProperty("maven.central.mirror.url"));
		if (url == null) {
			return new RemoteRepository.Builder("central", "default", CENTRAL_URL).build();
		}
		RemoteRepository.Builder builder = new RemoteRepository.Builder("central", "default", url);
		String username = firstNonEmpty(System.getenv("MAVEN_CENTRAL_MIRROR_USERNAME"),
				System.getProperty("maven.central.mirror.username"));
		String password = firstNonEmpty(System.getenv("MAVEN_CENTRAL_MIRROR_PASSWORD"),
				System.getProperty("maven.central.mirror.password"));
		if (username != null && password != null) {
			builder.setAuthentication(new AuthenticationBuilder().addUsername(username).addPassword(password).build());
		}
		return builder.build();
	}

	private static String firstNonEmpty(String... values) {
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				return value.trim();
			}
		}
		return null;
	}

}
