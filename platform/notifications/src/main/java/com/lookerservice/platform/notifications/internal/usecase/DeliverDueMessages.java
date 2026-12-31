package com.lookerservice.platform.notifications.internal.usecase;

import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.DueMessage;
import com.lookerservice.platform.notifications.internal.domain.RetryPolicy;
import com.lookerservice.platform.notifications.internal.persistence.OutgoingMessageRepository;
import com.lookerservice.platform.notifications.internal.sender.ChannelSender;

/** Sends the waiting messages every two seconds. */
@Component
public class DeliverDueMessages {

	private static final int MAX_PER_RUN = 100;

	private static final Logger log = LoggerFactory.getLogger(DeliverDueMessages.class);

	private final OutgoingMessageRepository messages;
	private final TransactionTemplate transaction;
	private final Map<Channel, ChannelSender> senders = new EnumMap<>(Channel.class);

	public DeliverDueMessages(OutgoingMessageRepository messages, TransactionTemplate transaction,
			List<ChannelSender> senders) {
		this.messages = messages;
		this.transaction = transaction;
		senders.forEach(sender -> this.senders.put(sender.channel(), sender));
		for (var channel : List.of(Channel.EMAIL, Channel.WHATSAPP, Channel.PUSH)) {
			if (!this.senders.containsKey(channel)) {
				throw new IllegalStateException("No sender is set up for " + channel + " messages");
			}
		}
	}

	@Scheduled(fixedDelay = 2000)
	public void execute() {
		for (int i = 0; i < MAX_PER_RUN; i++) {
			if (!Boolean.TRUE.equals(transaction.execute(status -> deliverNext()))) {
				return;
			}
		}
	}

	private boolean deliverNext() {
		var due = messages.lockNextDue();
		due.ifPresent(this::deliver);
		return due.isPresent();
	}

	private void deliver(DueMessage due) {
		var channel = due.message().channel();
		int attempts = due.attempts() + 1;
		try {
			senders.get(channel).send(due.message());
		}
		catch (Exception ex) {
			if (RetryPolicy.shouldGiveUp(attempts)) {
				log.warn("Gave up on {} message {}", channel, due.id(), ex);
				messages.markFailed(due.id(), attempts, ex.toString());
			}
			else {
				messages.retryAt(due.id(), attempts, ex.toString(),
						OffsetDateTime.now().plus(RetryPolicy.waitAfter(attempts)));
			}
			return;
		}
		messages.markSent(due.id(), attempts);
	}

}
