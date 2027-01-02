package com.lookerservice.staff.internal.domain;

import com.lookerservice.platform.notifications.models.Template;

public final class StaffMessages {

	public static final Template INVITATION = new Template("staff_invitation", "You are invited to LookerService",
			"Hello {name}, you are invited to the LookerService admin portal. You need an authenticator app on your "
					+ "phone, such as Google Authenticator. Open this link within 3 days to set up your account: {link}");

	public static final Template RESET_PASSWORD = new Template("staff_reset_password", "Reset your LookerService password",
			"Hello {name}, open this link within 30 minutes to choose a new password for the admin portal: {link} "
					+ "If you did not ask for this, you can ignore this email.");

	private StaffMessages() {
	}

}
