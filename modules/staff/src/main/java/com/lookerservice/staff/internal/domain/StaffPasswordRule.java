package com.lookerservice.staff.internal.domain;

import java.nio.charset.StandardCharsets;

import com.lookerservice.platform.errors.ApiException;

/** Stricter than for users, because staff can see and change much more. */
public final class StaffPasswordRule {

	/** The hashing method reads no more than this. */
	private static final int MAX_BYTES = 72;

	private StaffPasswordRule() {
	}

	public static void check(String password) {
		if (password.length() < 12) {
			throw ApiException.invalid("password_too_short", "Use at least 12 characters for your password.");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			throw ApiException.invalid("password_too_long", "This password is too long.");
		}
	}

}
