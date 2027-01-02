package com.lookerservice.provider.internal.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/** The part of a web address that names a provider or company, such as {@code kato-plumbing}. */
public final class Slug {

	private Slug() {
	}

	/** Adds a number when the address is taken. */
	public static String of(String name, Predicate<String> taken) {
		var base = simplify(name);
		return IntStream.iterate(1, i -> i + 1).mapToObj(i -> i == 1 ? base : base + "-" + i)
				.filter(taken.negate()).findFirst().orElseThrow();
	}

	public static boolean canBeMadeFrom(String name) {
		return !simplify(name).isEmpty();
	}

	private static String simplify(String name) {
		return Normalizer.normalize(name, Normalizer.Form.NFD).toLowerCase(Locale.ROOT)
				.replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
	}

}
