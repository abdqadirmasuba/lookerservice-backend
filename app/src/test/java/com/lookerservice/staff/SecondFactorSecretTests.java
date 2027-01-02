package com.lookerservice.staff;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.lookerservice.staff.internal.domain.SecondFactorSecret;

/** Compares with the examples in RFC 6238, which every authenticator app follows. Needs no database. */
class SecondFactorSecretTests {

	/** "12345678901234567890" in base32. */
	private final SecondFactorSecret secret = new SecondFactorSecret("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");

	@Test
	void makesTheSameCodesAsAuthenticatorApps() {
		Map.of(59L, "287082", 1111111109L, "081804", 1111111111L, "050471", 1234567890L, "005924", 2000000000L, "279037")
				.forEach((time, code) -> assertThat(secret.codeAt(time / 30)).isEqualTo(code));
	}

	@Test
	void acceptsOneStepEarlyOrLateOnly() {
		var now = Instant.ofEpochSecond(1_234_567_890);
		var step = SecondFactorSecret.stepAt(now);
		for (long near = step - 1; near <= step + 1; near++) {
			assertThat(secret.findStep(secret.codeAt(near), now)).contains(near);
		}
		assertThat(secret.findStep(secret.codeAt(step - 2), now)).isEmpty();
		assertThat(secret.findStep(secret.codeAt(step + 2), now)).isEmpty();
	}

}
