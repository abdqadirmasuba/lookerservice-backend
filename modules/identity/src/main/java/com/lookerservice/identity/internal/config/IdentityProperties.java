package com.lookerservice.identity.internal.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param sessionLifetime how long someone stays signed in without opening the website or app
 * @param googleClientIds the client IDs of the website, the Android app and the iOS app. Tokens made for
 * any other app are refused. When empty, Google sign-in is off
 */
@ConfigurationProperties("lookerservice.identity")
public record IdentityProperties(@DefaultValue("90d") Duration sessionLifetime,
		@DefaultValue List<String> googleClientIds) {
}
