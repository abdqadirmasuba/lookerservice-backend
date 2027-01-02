package com.lookerservice.catalog.internal.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import com.lookerservice.platform.errors.ApiException;

/** The part of a web address that names a group or service, such as {@code phone-repair}. */
public final class Slug {

	private Slug() {
	}

	/** Adds a number when the address is taken. */
	public static String of(String name, Predicate<String> taken) {
		var base = Normalizer.normalize(name, Normalizer.Form.NFD).toLowerCase(Locale.ROOT)
				.replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
		if (base.isEmpty()) {
			throw ApiException.invalid("name_invalid", "This name needs at least one letter or number.");
		}
		return IntStream.iterate(1, i -> i + 1).mapToObj(i -> i == 1 ? base : base + "-" + i)
				.filter(taken.negate()).findFirst().orElseThrow();
	}

}
