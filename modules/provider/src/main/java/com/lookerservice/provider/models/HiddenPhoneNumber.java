package com.lookerservice.provider.models;

import java.util.regex.Pattern;

/** Clients sign in to see contacts, so a phone number in a public text is something for staff to look at. */
public final class HiddenPhoneNumber {

	/** Nine digits or more, also with spaces, dots, dashes or brackets between them. */
	private static final Pattern PHONE = Pattern.compile("\\d(?:[\\s().-]*\\d){8,}");

	private HiddenPhoneNumber() {
	}

	public static boolean isIn(String text) {
		return PHONE.matcher(text).find();
	}

}
