package com.lookerservice.platform.notifications.internal.domain;

import java.util.List;
import java.util.Map;

import com.lookerservice.platform.notifications.models.Template;

/**
 * A message ready to leave the app.
 *
 * @param destination an email address, phone number or push token
 * @param parameters the values used in the body, in order, for WhatsApp templates
 */
public record OutgoingMessage(Channel channel, String destination, String template, String title, String body,
		List<String> parameters) {

	public static OutgoingMessage of(Channel channel, String destination, Template template, Map<String, ?> values) {
		return new OutgoingMessage(channel, destination, template.name(), template.title(values), template.body(values),
				template.parameters(values));
	}

}
