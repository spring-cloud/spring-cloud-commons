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

package org.springframework.cloud.bootstrap;

import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.bootstrap.BootstrapContext;
import org.springframework.boot.bootstrap.BootstrapRegistry;
import org.springframework.boot.bootstrap.BootstrapRegistryInitializer;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.cloud.bootstrap.encrypt.KeyProperties;
import org.springframework.cloud.bootstrap.encrypt.RsaProperties;
import org.springframework.cloud.bootstrap.encrypt.TextEncryptorUtils;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.util.ClassUtils;

/**
 * Bootstrapper.
 *
 * @author Marcin Grzejszczak
 * @since 3.0.0
 */
public class TextEncryptorConfigBootstrapper implements BootstrapRegistryInitializer {

	/**
	 * RsaSecretEncryptor present.
	 */
	public static final boolean RSA_IS_PRESENT = ClassUtils
		.isPresent("org.springframework.security.crypto.encrypt.RsaSecretEncryptor", null);

	/**
	 * RsaSecretEncryptor present.
	 */
	public static final boolean BCPROV_IS_PRESENT = ClassUtils.isPresent("org.bouncycastle.asn1.ASN1Sequence", null);

	@Override
	@SuppressWarnings("NullAway")
	public void initialize(BootstrapRegistry registry) {
		if (!ClassUtils.isPresent("org.springframework.security.crypto.encrypt.TextEncryptor", null)) {
			return;
		}

		registry.registerIfAbsent(KeyProperties.class,
				context -> context.get(Binder.class)
					.bind(KeyProperties.PREFIX, KeyProperties.class)
					.orElseGet(KeyProperties::new));
		if (RSA_IS_PRESENT && BCPROV_IS_PRESENT) {
			registry.registerIfAbsent(RsaProperties.class,
					context -> context.get(Binder.class)
						.bind(RsaProperties.PREFIX, RsaProperties.class)
						.orElseGet(RsaProperties::new));
		}
		TextEncryptorUtils.register(registry);

		// promote beans to context
		registry.addCloseListener(event -> {
			ConfigurableEnvironment environment = event.getApplicationContext().getEnvironment();
			if (TextEncryptorUtils.isLegacyBootstrap(environment)) {
				return;
			}
			BootstrapContext bootstrapContext = event.getBootstrapContext();
			KeyProperties keyProperties = bootstrapContext.get(KeyProperties.class);
			RsaProperties rsaProperties = null;
			if (RSA_IS_PRESENT && BCPROV_IS_PRESENT) {
				rsaProperties = bootstrapContext.get(RsaProperties.class);
			}
			if (bootstrapContext.get(TextEncryptor.class) instanceof TextEncryptorUtils.FailsafeTextEncryptor failsafe
					&& failsafe.getDelegate() == null) {
				// an EnvironmentPostProcessor may have added keys after the bootstrap
				Binder binder = Binder.get(environment);
				KeyProperties lateKeyProperties = binder.bindOrCreate(KeyProperties.PREFIX, KeyProperties.class);
				if (TextEncryptorUtils.keysConfigured(lateKeyProperties)) {
					keyProperties = lateKeyProperties;
					if (rsaProperties != null) {
						rsaProperties = binder.bindOrCreate(RsaProperties.PREFIX, RsaProperties.class);
					}
					failsafe.setDelegate(TextEncryptorUtils.createTextEncryptor(keyProperties, rsaProperties));
				}
			}
			ConfigurableListableBeanFactory beanFactory = event.getApplicationContext().getBeanFactory();
			if (keyProperties != null) {
				beanFactory.registerSingleton("keyProperties", keyProperties);
			}
			if (rsaProperties != null) {
				beanFactory.registerSingleton("rsaProperties", rsaProperties);
			}
			TextEncryptorUtils.promote(bootstrapContext, beanFactory);
		});
	}

	@Deprecated
	public static boolean keysConfigured(KeyProperties properties) {
		return TextEncryptorUtils.keysConfigured(properties);
	}

	@Deprecated
	public static class FailsafeTextEncryptor extends TextEncryptorUtils.FailsafeTextEncryptor {

	}

}
