package com.lookerservice.media.internal.config;

import java.net.URI;

import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import com.lookerservice.media.internal.storage.FileStorage;
import com.lookerservice.media.internal.storage.NoFileStorage;
import com.lookerservice.media.internal.storage.R2FileStorage;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(R2Properties.class)
class StorageConfiguration {

	@Bean
	FileStorage fileStorage(R2Properties r2, Environment environment) {
		if (r2.isEmpty() && !environment.acceptsProfiles(Profiles.of("prod"))) {
			LoggerFactory.getLogger(StorageConfiguration.class)
					.warn("Uploads are off until the R2 slots in .env are filled in");
			return new NoFileStorage();
		}
		if (!r2.emptySlots().isEmpty()) {
			throw new IllegalStateException("Cloudflare R2 also needs " + String.join(", ", r2.emptySlots()));
		}
		return new R2FileStorage(URI.create("https://" + r2.accountId() + ".r2.cloudflarestorage.com"),
				r2.accessKeyId(), r2.secretAccessKey(), r2.bucket());
	}

}
