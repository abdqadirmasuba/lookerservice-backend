package com.lookerservice.staff.internal.usecase.link;

import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.NotificationsApi;
import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.config.StaffProperties;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.StaffMessages;
import com.lookerservice.staff.internal.domain.StaffUser;
import com.lookerservice.staff.internal.persistence.EmailLinkRepository;

/** Emails a link to a page of the admin portal. Earlier links to this person stop working. */
@Component
public class SendLink {

	private final EmailLinkRepository links;
	private final NotificationsApi notifications;
	private final StaffProperties properties;

	public SendLink(EmailLinkRepository links, NotificationsApi notifications, StaffProperties properties) {
		this.links = links;
		this.notifications = notifications;
		this.properties = properties;
	}

	@Transactional
	public void execute(StaffUser staff, LinkPurpose purpose) {
		var token = SecretToken.create();
		links.deleteAll(staff.id());
		links.add(staff.id(), purpose, token);
		var template = switch (purpose) {
			case INVITATION -> StaffMessages.INVITATION;
			case RESET_PASSWORD -> StaffMessages.RESET_PASSWORD;
		};
		// After the #, so that browsers do not send the token to any server or write it in its logs.
		var link = properties.portalUrl() + "/" + purpose.page() + "#token=" + token.value();
		notifications.email(staff.email(), template, Map.of("name", staff.name(), "link", link));
	}

}
