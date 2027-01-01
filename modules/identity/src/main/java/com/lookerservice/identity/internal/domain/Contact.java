package com.lookerservice.identity.internal.domain;

import java.util.Locale;
import java.util.regex.Pattern;

import com.lookerservice.platform.errors.ApiException;

/** An email address or phone number, always written in one way so that it can be compared. */
public record Contact(ContactKind kind, String value) {

	private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");
	private static final Pattern PHONE = Pattern.compile("\\+[1-9]\\d{7,14}");

	/** Reads what someone typed in the "email or phone" field. */
	public static Contact parse(String text) {
		return text.contains("@") ? email(text) : phone(text);
	}

	public static Contact email(String text) {
		var email = text.strip().toLowerCase(Locale.ROOT);
		if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
			throw ApiException.invalid("contact_invalid", "This is not a valid email address.");
		}
		return new Contact(ContactKind.EMAIL, email);
	}

	/** A number without a country code is taken as Ugandan. */
	public static Contact phone(String text) {
		var phone = text.replaceAll("[\\s()-]", "");
		if (phone.startsWith("00")) {
			phone = "+" + phone.substring(2);
		}
		else if (phone.matches("0\\d{9}")) {
			phone = "+256" + phone.substring(1);
		}
		else if (phone.matches("256\\d{9}")) {
			phone = "+" + phone;
		}
		if (!PHONE.matcher(phone).matches()) {
			throw ApiException.invalid("contact_invalid", "This is not a valid phone number.");
		}
		return new Contact(ContactKind.PHONE, phone);
	}

}
