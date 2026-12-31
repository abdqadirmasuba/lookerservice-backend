package com.lookerservice.platform.notifications.internal.sender;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param from the address emails come from; the email service must have approved it
 * @param fromName the name people see next to it
 */
@ConfigurationProperties("lookerservice.notifications.email")
record EmailProperties(String from, String fromName) {
}
