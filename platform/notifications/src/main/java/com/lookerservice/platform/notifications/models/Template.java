package com.lookerservice.platform.notifications.models;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The text of a message, with values in braces. The module that sends the message keeps its templates, for example
 * {@code new Template("worker_invited", "You are invited", "{business} invited you to join as {job}.")}.
 *
 * @param name for WhatsApp, this must be the name of the approved template at Meta, with the same values in the
 * same order
 */
public record Template(String name, String title, String body) {

	private static final Pattern VALUE = Pattern.compile("\\{(\\w+)}");

	public String title(Map<String, ?> values) {
		return fill(title, values);
	}

	public String body(Map<String, ?> values) {
		return fill(body, values);
	}

	/** The values used in the body, in the order they appear. */
	public List<String> parameters(Map<String, ?> values) {
		var parameters = new ArrayList<String>();
		VALUE.matcher(body).results().forEach(match -> parameters.add(value(match.group(1), values)));
		return parameters;
	}

	private String fill(String text, Map<String, ?> values) {
		return VALUE.matcher(text).replaceAll(match -> Matcher.quoteReplacement(value(match.group(1), values)));
	}

	private String value(String key, Map<String, ?> values) {
		var value = values.get(key);
		if (value == null) {
			throw new IllegalArgumentException("Template " + name + " needs a value for " + key);
		}
		return value.toString();
	}

}
