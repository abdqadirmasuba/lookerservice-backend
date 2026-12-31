package com.lookerservice.platform.notifications.internal.persistence;

import static com.lookerservice.platform.notifications.internal.persistence.db.Tables.MESSAGE;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.jooq.UpdateSetMoreStep;
import org.springframework.stereotype.Repository;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.DueMessage;
import com.lookerservice.platform.notifications.internal.domain.MessageStatus;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;
import com.lookerservice.platform.notifications.internal.persistence.db.tables.records.MessageRecord;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Email, WhatsApp and push messages on their way out. */
@Repository
public class OutgoingMessageRepository {

	private final DSLContext db;
	private final JsonMapper json;

	public OutgoingMessageRepository(DSLContext db, JsonMapper json) {
		this.db = db;
		this.json = json;
	}

	/** @param userId null when the person has no account yet */
	public void queue(OutgoingMessage message, UUID userId) {
		db.insertInto(MESSAGE)
				.set(MESSAGE.CHANNEL, message.channel().name())
				.set(MESSAGE.USER_ID, userId)
				.set(MESSAGE.DESTINATION, message.destination())
				.set(MESSAGE.TEMPLATE, message.template())
				.set(MESSAGE.TITLE, message.title())
				.set(MESSAGE.BODY, message.body())
				.set(MESSAGE.PARAMETERS, JSONB.valueOf(json.writeValueAsString(message.parameters())))
				.set(MESSAGE.STATUS, MessageStatus.PENDING.name())
				.set(MESSAGE.NEXT_ATTEMPT_AT, OffsetDateTime.now())
				.execute();
	}

	/** Locks the message until the transaction ends. One that another copy of the app is sending is skipped. */
	public Optional<DueMessage> lockNextDue() {
		return db.selectFrom(MESSAGE)
				.where(MESSAGE.STATUS.eq(MessageStatus.PENDING.name()), MESSAGE.NEXT_ATTEMPT_AT.le(OffsetDateTime.now()))
				.orderBy(MESSAGE.NEXT_ATTEMPT_AT)
				.limit(1).forUpdate().skipLocked()
				.fetchOptional(this::toDueMessage);
	}

	public void markSent(UUID id, int attempts) {
		var now = OffsetDateTime.now();
		finish(attempts, MessageStatus.SENT).set(MESSAGE.SENT_AT, now).setNull(MESSAGE.LAST_ERROR)
				.where(MESSAGE.ID.eq(id)).execute();
	}

	public void markFailed(UUID id, int attempts, String error) {
		finish(attempts, MessageStatus.FAILED).set(MESSAGE.LAST_ERROR, error).where(MESSAGE.ID.eq(id)).execute();
	}

	public void retryAt(UUID id, int attempts, String error, OffsetDateTime nextAttemptAt) {
		db.update(MESSAGE)
				.set(MESSAGE.ATTEMPTS, attempts)
				.set(MESSAGE.LAST_ERROR, error)
				.set(MESSAGE.NEXT_ATTEMPT_AT, nextAttemptAt)
				.set(MESSAGE.UPDATED_AT, OffsetDateTime.now())
				.where(MESSAGE.ID.eq(id)).execute();
	}

	/** The text can hold a sign-in code, so it is not kept once we are done with it. */
	private UpdateSetMoreStep<MessageRecord> finish(int attempts, MessageStatus status) {
		return db.update(MESSAGE)
				.set(MESSAGE.STATUS, status.name())
				.set(MESSAGE.ATTEMPTS, attempts)
				.set(MESSAGE.UPDATED_AT, OffsetDateTime.now())
				.setNull(MESSAGE.NEXT_ATTEMPT_AT)
				.setNull(MESSAGE.TITLE)
				.setNull(MESSAGE.BODY)
				.setNull(MESSAGE.PARAMETERS);
	}

	private DueMessage toDueMessage(MessageRecord row) {
		var parameters = json.readValue(row.getParameters().data(), new TypeReference<List<String>>() {
		});
		return new DueMessage(row.getId(), row.getAttempts(), new OutgoingMessage(Channel.valueOf(row.getChannel()),
				row.getDestination(), row.getTemplate(), row.getTitle(), row.getBody(), parameters));
	}

}
