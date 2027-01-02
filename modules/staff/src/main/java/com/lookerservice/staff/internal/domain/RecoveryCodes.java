package com.lookerservice.staff.internal.domain;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.lookerservice.platform.security.models.SecretToken;

/** Shown once, for the person to keep somewhere safe. */
public record RecoveryCodes(List<String> values) {

	private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

	public static RecoveryCodes create() {
		var random = new SecureRandom();
		return new RecoveryCodes(Stream.generate(() -> random.ints(16, 0, LETTERS.length())
				.mapToObj(i -> String.valueOf(LETTERS.charAt(i))).collect(Collectors.joining())
				.replaceAll("(.{4})(?!$)", "$1-")).limit(8).toList());
	}

	public List<String> hashes() {
		return values.stream().map(RecoveryCodes::hash).toList();
	}

	/** The codes are long and random, so they need no slow hashing. */
	public static String hash(String code) {
		return new SecretToken(code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT)).hash();
	}

	/** Keeps the codes out of logs. */
	@Override
	public String toString() {
		return "RecoveryCodes";
	}

}
