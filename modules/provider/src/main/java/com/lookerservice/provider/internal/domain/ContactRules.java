package com.lookerservice.provider.internal.domain;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.models.ContactChannel;
import com.lookerservice.provider.models.ProviderContact;

/** Checks contacts, and writes each kind in one way. */
public final class ContactRules {

	private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");
	private static final Pattern PHONE = Pattern.compile("\\+[1-9]\\d{7,14}");

	private ContactRules() {
	}

	public static ProviderContact clean(ContactChannel channel, String text) {
		return new ProviderContact(channel, switch (channel) {
			case PHONE, WHATSAPP -> phone(text);
			case EMAIL -> email(text);
			case FACEBOOK -> link(text, List.of("facebook.com", "fb.com", "fb.me"));
			case INSTAGRAM -> link(text, List.of("instagram.com"));
			case TIKTOK -> link(text, List.of("tiktok.com"));
			case X -> link(text, List.of("x.com", "twitter.com"));
			case YOUTUBE -> link(text, List.of("youtube.com", "youtu.be"));
			case LINKEDIN -> link(text, List.of("linkedin.com"));
		});
	}

	/** A number without a country code is taken as Ugandan. */
	private static String phone(String text) {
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
			throw ApiException.invalid("contact_invalid", "This is not a valid phone number: " + text);
		}
		return phone;
	}

	private static String email(String text) {
		var email = text.strip().toLowerCase(Locale.ROOT);
		if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
			throw ApiException.invalid("contact_invalid", "This is not a valid email address: " + text);
		}
		return email;
	}

	/** Only links to the site itself, so that nobody is led somewhere unexpected. */
	private static String link(String text, List<String> sites) {
		var address = text.strip().replaceFirst("(?i)^https?://", "");
		try {
			var link = URI.create("https://" + address);
			var host = link.getHost() == null ? "" : link.getHost().toLowerCase(Locale.ROOT);
			var known = sites.stream().anyMatch(site -> host.equals(site) || host.endsWith("." + site));
			if (known && link.getUserInfo() == null && link.getPort() == -1 && link.getPath().length() > 1) {
				return link.toString();
			}
		}
		catch (IllegalArgumentException ex) {
			// Not a link at all: the same answer as for a wrong one.
		}
		throw ApiException.invalid("contact_invalid", "This is not a link to a page on " + sites.getFirst() + ": " + text);
	}

}
