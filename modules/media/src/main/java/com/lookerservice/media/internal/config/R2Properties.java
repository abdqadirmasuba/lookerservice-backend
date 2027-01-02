package com.lookerservice.media.internal.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The login and bucket of Cloudflare R2. All empty: uploads are off.
 *
 * @param bucket holds all files of this environment. Never give it a public address: it also holds documents
 */
@ConfigurationProperties("lookerservice.media.r2")
public record R2Properties(@DefaultValue("") String accountId, @DefaultValue("") String accessKeyId,
		@DefaultValue("") String secretAccessKey, @DefaultValue("") String bucket) {

	/** The names in .env that have no value. */
	public List<String> emptySlots() {
		return slots().entrySet().stream().filter(slot -> slot.getValue().isBlank()).map(Map.Entry::getKey).toList();
	}

	public boolean isEmpty() {
		return emptySlots().size() == slots().size();
	}

	private Map<String, String> slots() {
		var slots = new LinkedHashMap<String, String>();
		slots.put("R2_ACCOUNT_ID", accountId);
		slots.put("R2_ACCESS_KEY_ID", accessKeyId);
		slots.put("R2_SECRET_ACCESS_KEY", secretAccessKey);
		slots.put("R2_BUCKET", bucket);
		return slots;
	}

	/** Leaves the secret out, so that it never ends up in a log. */
	@Override
	public String toString() {
		return "R2Properties[bucket=" + bucket + "]";
	}

}
