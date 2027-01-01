package com.lookerservice.identity.internal.domain;

import com.lookerservice.platform.notifications.models.Template;

/** For WhatsApp, templates with these names and values must be approved at Meta. */
public final class IdentityMessages {

	public static final Template CODE = new Template("verification_code", "Your LookerService code",
			"{code} is your LookerService code. It works for 10 minutes. Do not share it with anyone.");

	public static final Template ACCOUNT_EXISTS = new Template("account_exists", "You already have an account",
			"Someone, probably you, tried to use this contact on LookerService, but it already has an account. "
					+ "Sign in with it, or reset your password if you forgot it.");

	private IdentityMessages() {
	}

}
