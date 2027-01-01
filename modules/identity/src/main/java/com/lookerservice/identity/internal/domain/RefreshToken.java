package com.lookerservice.identity.internal.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** A long random value that keeps someone signed in. Only its hash is stored. */
public record RefreshToken(String value) {

	private static final SecureRandom RANDOM = new SecureRandom();

	public static RefreshToken create() {
		var bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return new RefreshToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
	}

	public String hash() {
		try {
			var digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

	/** Keeps the token out of logs. */
	@Override
	public String toString() {
		return "RefreshToken";
	}

}
