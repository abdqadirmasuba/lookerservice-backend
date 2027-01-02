package com.lookerservice.staff.internal.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param sessionLifetime how long after sign-in staff must sign in again, even when they stay busy
 * @param secondFactorKey encrypts the second-factor secrets; at least 32 characters. If it changes, all staff
 * have to set up their second factor again
 * @param portalUrl where the admin portal is, for the links in emails
 * @param firstEmail who is invited as super admin while there is no active staff; can be empty
 */
@ConfigurationProperties("lookerservice.staff")
public record StaffProperties(@DefaultValue("12h") Duration sessionLifetime, String secondFactorKey, String portalUrl,
		@DefaultValue("") String firstEmail) {
}
