package com.lookerservice.identity.internal.usecase.code;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.platform.notifications.NotificationsApi;
import com.lookerservice.platform.notifications.models.Template;

/** Reaches a contact in the way that fits it: email, or WhatsApp for a phone number. */
@Component
public class SendMessage {

	private final NotificationsApi notifications;

	public SendMessage(NotificationsApi notifications) {
		this.notifications = notifications;
	}

	public void execute(Contact contact, Template template, Map<String, ?> values) {
		switch (contact.kind()) {
			case EMAIL -> notifications.email(contact.value(), template, values);
			case PHONE -> notifications.whatsapp(contact.value(), template, values);
		}
	}

}
