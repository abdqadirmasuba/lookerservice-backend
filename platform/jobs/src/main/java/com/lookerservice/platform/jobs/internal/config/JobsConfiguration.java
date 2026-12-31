package com.lookerservice.platform.jobs.internal.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} methods everywhere in the app. Tests switch it off and call the work directly. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lookerservice.jobs.enabled", matchIfMissing = true)
@EnableScheduling
class JobsConfiguration {
}
