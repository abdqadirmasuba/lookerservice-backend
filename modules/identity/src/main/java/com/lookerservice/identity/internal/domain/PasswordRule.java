package com.lookerservice.identity.internal.domain;

import java.nio.charset.StandardCharsets;

import com.lookerservice.platform.errors.ApiException;

public final class PasswordRule {

	/** The hashing method reads no more than this. */
	private static final int MAX_BYTES = 72;

	private PasswordRule() {
	}

	public static void check(String password) {
		if (password.length() < 8) {
			throw ApiException.invalid("password_too_short", "Use at least 8 characters for your password.");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			throw ApiException.invalid("password_too_long", "This password is too long.");
		}
	}

}
