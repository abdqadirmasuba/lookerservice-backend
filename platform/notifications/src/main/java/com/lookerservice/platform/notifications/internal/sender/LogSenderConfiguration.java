package com.lookerservice.platform.notifications.internal.sender;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.lookerservice.platform.notifications.internal.domain.Channel;

/** WhatsApp and push messages go to the log until their services are connected. */
@Configuration(proxyBeanMethods = false)
@Profile("!prod")
class LogSenderConfiguration {

	@Bean
	ChannelSender whatsappSender() {
		return new LogSender(Channel.WHATSAPP);
	}

	@Bean
	ChannelSender pushSender() {
		return new LogSender(Channel.PUSH);
	}

}
