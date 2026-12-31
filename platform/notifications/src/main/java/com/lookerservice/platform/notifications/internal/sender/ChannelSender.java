package com.lookerservice.platform.notifications.internal.sender;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;

/** Hands a message to the outside service for one channel. Throws when the service does not accept it. */
public interface ChannelSender {

	Channel channel();

	void send(OutgoingMessage message) throws Exception;

}
