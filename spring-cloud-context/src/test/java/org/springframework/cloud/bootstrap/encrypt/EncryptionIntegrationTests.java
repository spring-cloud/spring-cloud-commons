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

package org.springframework.cloud.bootstrap.encrypt;

import java.util.HashMap;

import org.junit.jupiter.api.Test;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.bootstrap.BootstrapRegistry.InstanceSupplier;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.cloud.context.refresh.ContextRefresher;
import org.springframework.cloud.context.test.TestConfigDataLocationResolver;
import org.springframework.cloud.context.test.TestEnvPostProcessor;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDAssertions.then;

public class EncryptionIntegrationTests {

	@Test
	public void legacySymmetricPropertyValues() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.cloud.bootstrap.enabled=true", "encrypt.key:pie",
					"foo.password:{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getEnvironment().getProperty("foo.password")).isEqualTo("test");
	}

	@Test
	public void legacySymmetricConfigurationProperties() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.cloud.bootstrap.enabled=true", "encrypt.key:pie",
					"foo.password:{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getBean(PasswordProperties.class).getPassword()).isEqualTo("test");
	}

	@Test
	public void propSymmetricPropertyValues() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.cloud.bootstrap.enabled=true", "encrypt.key:pie",
					"foo.password:{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getEnvironment().getProperty("foo.password")).isEqualTo("test");
	}

	@Test
	public void propSymmetricConfigurationProperties() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.cloud.bootstrap.enabled=true", "encrypt.key:pie",
					"foo.password:{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getBean(PasswordProperties.class).getPassword()).isEqualTo("test");
	}

	@Test
	public void symmetricPropertyValuesFailOnError() {
		assertThatThrownBy(() -> {
			ConfigurableApplicationContext context = new SpringApplicationBuilder(TestAutoConfiguration.class)
				.web(WebApplicationType.NONE)
				.properties("spring.config.use-legacy-processing=false", "encrypt.key:pie",
						"foo.password:{cipher}ZZZbf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
				.run();
		}).isInstanceOf(IllegalStateException.class).hasMessageContaining("Cannot decrypt");
	}

	@Test
	public void symmetricPropertyValuesFailOnErrorFalse() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestAutoConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("encrypt.fail-on-error=false", "spring.config.use-legacy-processing=false", "encrypt.key:pie",
					"foo.password:{cipher}ZZZbf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getEnvironment().getProperty("foo.password")).isEmpty();
	}

	@Test
	public void symmetricPropertyValues() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestAutoConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.config.use-legacy-processing=false", "encrypt.key:pie",
					"foo.password:{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getEnvironment().getProperty("foo.password")).isEqualTo("test");
	}

	@Test
	public void decryptEnvironmentPostProcessorDisabled() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestAutoConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.config.use-legacy-processing=false", "encrypt.key:pie",
					"spring.cloud.decrypt-environment-post-processor.enabled=false",
					"foo.password:{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getEnvironment().getProperty("foo.password")).startsWith("{cipher}bf2945");
	}

	@Test
	public void symmetricConfigurationProperties() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestAutoConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.config.use-legacy-processing=false", "encrypt.key:pie",
					"foo.password:{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")
			.run();
		then(context.getBean(PasswordProperties.class).getPassword()).isEqualTo("test");
	}

	@Test
	public void decryptAfterRefresh() {
		TestConfigDataLocationResolver.config.put("foo.password",
				"{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95");
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestAutoConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("encrypt.key:pie", TestEnvPostProcessor.EPP_ENABLED + "=true",
					"spring.cloud.refresh.enabled:true")
			.run();
		TextEncryptor encryptor = context.getBean(TextEncryptor.class);
		ContextRefresher refresher = context.getBean(ContextRefresher.class);
		ConfigurableEnvironment env = context.getBean(ConfigurableEnvironment.class);
		then(env.getProperty("foo.password")).isEqualTo("test");
		TestConfigDataLocationResolver.config.put("foo.password", "{cipher}" + encryptor.encrypt("newValue"));
		refresher.refresh();
		then(env.getProperty("foo.password")).isEqualTo("newValue");
		context.close();
		TestConfigDataLocationResolver.config.clear();
	}

	@Test
	public void failsafeTextEncryptor() {
		ConfigurableApplicationContext context = new SpringApplicationBuilder(
				EncryptionIntegrationTests.TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties()
			.run();
		then(context.getBean(TextEncryptor.class)).isInstanceOf(TextEncryptorUtils.FailsafeTextEncryptor.class);
	}

	@Test
	public void failsafeShouldHaveDelegate() {
		TestConfigDataLocationResolver.config.put("foo.password",
				"{cipher}bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95");
		ConfigurableApplicationContext context = new SpringApplicationBuilder(TestAutoConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("spring.config.import=testdatasource:,classpath:application-failsafe.properties",
					"createfailsafedelegate=true")
			.run();
		ConfigurableEnvironment env = context.getBean(ConfigurableEnvironment.class);
		then(env.getProperty("foo.password")).isEqualTo("test");
		context.close();
		TestConfigDataLocationResolver.config.clear();
	}

	// gh-1619
	@Test
	public void keyAddedByEnvironmentPostProcessor() {
		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("late.encrypt.key=pie")
			.run()) {
			then(context.getBean(TextEncryptor.class)
				.decrypt("bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")).isEqualTo("test");
			then(context.getBean(KeyProperties.class).getKey()).isEqualTo("pie");
		}
	}

	// gh-1619
	@Test
	public void keyStoreAddedByEnvironmentPostProcessor() {
		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("late.encrypt.key-store.location=classpath:/server.jks",
					"late.encrypt.key-store.password=letmein", "late.encrypt.key-store.alias=mytestkey",
					"late.encrypt.key-store.secret=changeme", "late.encrypt.rsa.strong=true")
			.run()) {
			TextEncryptor encryptor = context.getBean(TextEncryptor.class);
			then(encryptor.decrypt(encryptor.encrypt("test"))).isEqualTo("test");
			then(context.getBean(KeyProperties.class).getKeyStore().getAlias()).isEqualTo("mytestkey");
			then(context.getBean(RsaProperties.class).isStrong()).isTrue();
		}
	}

	// gh-1619
	@Test
	public void keyAddedByEnvironmentPostProcessorDoesNotReplaceBootstrapKey() {
		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.properties("encrypt.key=pie", "late.encrypt.key=late")
			.run()) {
			then(context.getBean(TextEncryptor.class)
				.decrypt("bf29452295df354e6153c5b31b03ef23c70e55fba24299aa85c63438f1c43c95")).isEqualTo("test");
			then(context.getBean(KeyProperties.class).getKey()).isEqualTo("pie");
		}
	}

	// gh-1619
	@Test
	public void keyAddedByEnvironmentPostProcessorDoesNotReplaceCustomTextEncryptor() {
		TextEncryptor custom = Encryptors.noOpText();
		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.addBootstrapRegistryInitializer(
					registry -> registry.register(TextEncryptor.class, InstanceSupplier.of(custom)))
			.properties("late.encrypt.key=pie")
			.run()) {
			then(context.getBean(TextEncryptor.class)).isSameAs(custom);
		}
	}

	// gh-1619
	@Test
	public void keyAddedByEnvironmentPostProcessorDoesNotReplaceDelegate() {
		TextEncryptor delegate = Encryptors.noOpText();
		TextEncryptorUtils.FailsafeTextEncryptor failsafe = new TextEncryptorUtils.FailsafeTextEncryptor();
		failsafe.setDelegate(delegate);
		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
			.web(WebApplicationType.NONE)
			.addBootstrapRegistryInitializer(
					registry -> registry.register(TextEncryptor.class, InstanceSupplier.of(failsafe)))
			.properties("late.encrypt.key=pie")
			.run()) {
			then(context.getBean(TextEncryptor.class)).isSameAs(failsafe);
			then(failsafe.getDelegate()).isSameAs(delegate);
		}
	}

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties(PasswordProperties.class)
	protected static class TestConfiguration {

	}

	@Configuration(proxyBeanMethods = false)
	@EnableAutoConfiguration
	@EnableConfigurationProperties(PasswordProperties.class)
	protected static class TestAutoConfiguration {

	}

	/**
	 * Adds the properties below <code>late</code> after the config data has been
	 * processed.
	 */
	static class LatePropertiesEnvironmentPostProcessor implements EnvironmentPostProcessor {

		@Override
		public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
			Binder.get(environment)
				.bind("late", Bindable.mapOf(String.class, String.class))
				.ifBound(late -> environment.getPropertySources()
					.addFirst(new MapPropertySource("late", new HashMap<>(late))));
		}

	}

	@ConfigurationProperties("foo")
	protected static class PasswordProperties {

		private String password;

		public String getPassword() {
			return this.password;
		}

		public void setPassword(String password) {
			this.password = password;
		}

	}

}
