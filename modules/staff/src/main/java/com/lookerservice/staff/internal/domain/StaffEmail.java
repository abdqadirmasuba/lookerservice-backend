package com.lookerservice.staff.internal.domain;

import java.util.Locale;

/** Email addresses are always stored and compared in one form. */
public final class StaffEmail {

	private StaffEmail() {
	}

	public static String normalize(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

}
