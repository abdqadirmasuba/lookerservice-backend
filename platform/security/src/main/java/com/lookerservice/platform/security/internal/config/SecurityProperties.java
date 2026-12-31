package com.lookerservice.platform.security.internal.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param tokenSecret signs access tokens; at least 32 characters. When empty, a new one is made at each start.
 * @param accessTokenLifetime how long an access token works
 */
@ConfigurationProperties("lookerservice.security")
public record SecurityProperties(@DefaultValue("") String tokenSecret, @DefaultValue("15m") Duration accessTokenLifetime) {
}
