package com.lookerservice.platform.audit;

/** Records who did what. The person and their IP address are taken from the current request. */
public interface AuditApi {

	/**
	 * Call this in the same transaction as the change, so neither is saved without the other.
	 * Never pass passwords, codes or tokens.
	 *
	 * @param action what happened, such as {@code provider.suspended}
	 * @param targetType what it happened to, such as {@code provider}
	 * @param before the old values, or null
	 * @param after the new values, or null
	 */
	void record(String action, String targetType, Object targetId, Object before, Object after);

}
