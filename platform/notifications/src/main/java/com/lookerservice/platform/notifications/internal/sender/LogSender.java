package com.lookerservice.platform.notifications.internal.sender;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;

/** Writes messages to the log instead of sending them. Never used in production, where codes must stay out of the log. */
record LogSender(Channel channel) implements ChannelSender {

	private static final Logger log = LoggerFactory.getLogger(LogSender.class);

	@Override
	public void send(OutgoingMessage message) {
		log.info("{} to {}: {} | {}", channel, message.destination(), message.title(), message.body());
	}

}
