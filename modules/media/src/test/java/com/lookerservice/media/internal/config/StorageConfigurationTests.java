package com.lookerservice.media.internal.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import com.lookerservice.media.internal.storage.R2FileStorage;

class StorageConfigurationTests {

	private static final R2Properties EMPTY = new R2Properties("", "", "", "");

	private final StorageConfiguration configuration = new StorageConfiguration();
	private final MockEnvironment development = new MockEnvironment();

	@Test
	void theAppStartsWithoutKeysExceptInProduction() {
		assertThat(configuration.fileStorage(EMPTY, development).isAvailable()).isFalse();
		var production = new MockEnvironment();
		production.setActiveProfiles("prod");
		assertThatIllegalStateException().isThrownBy(() -> configuration.fileStorage(EMPTY, production))
				.withMessageContaining("R2_ACCOUNT_ID");
	}

	@Test
	void saysWhichSlotsAreStillEmpty() {
		var half = new R2Properties("account", "key", "", "");
		assertThatIllegalStateException().isThrownBy(() -> configuration.fileStorage(half, development))
				.withMessage("Cloudflare R2 also needs R2_SECRET_ACCESS_KEY, R2_BUCKET");
	}

	@Test
	void usesR2OnceAllSlotsAreFilled() {
		var full = new R2Properties("account", "key", "hidden-secret", "bucket");
		assertThat(configuration.fileStorage(full, development)).isInstanceOf(R2FileStorage.class);
		assertThat(full.toString()).doesNotContain("hidden-secret");
	}

}
