package com.lookerservice.platform.notifications.internal.persistence;

import static com.lookerservice.platform.notifications.internal.persistence.db.Tables.MESSAGE;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.InAppMessage;
import com.lookerservice.platform.notifications.internal.domain.MessageStatus;

/** The messages users read in their list on the website and app. */
@Repository
public class InAppMessageRepository {

	private final DSLContext db;

	public InAppMessageRepository(DSLContext db) {
		this.db = db;
	}

	public void add(UUID userId, String template, String title, String body) {
		db.insertInto(MESSAGE)
				.set(MESSAGE.CHANNEL, Channel.IN_APP.name())
				.set(MESSAGE.USER_ID, userId)
				.set(MESSAGE.TEMPLATE, template)
				.set(MESSAGE.TITLE, title)
				.set(MESSAGE.BODY, body)
				.set(MESSAGE.STATUS, MessageStatus.SENT.name())
				.set(MESSAGE.SENT_AT, OffsetDateTime.now())
				.execute();
	}

	/** Newest first. */
	public List<InAppMessage> find(UUID userId, int page, int size) {
		return db.selectFrom(MESSAGE).where(of(userId))
				.orderBy(MESSAGE.CREATED_AT.desc(), MESSAGE.ID.desc())
				.limit(size).offset((long) page * size)
				.fetch(row -> new InAppMessage(row.getId(), row.getTemplate(), row.getTitle(), row.getBody(),
						row.getCreatedAt(), row.getReadAt()));
	}

	public int countUnread(UUID userId) {
		return db.fetchCount(MESSAGE, of(userId).and(MESSAGE.READ_AT.isNull()));
	}

	public boolean exists(UUID userId, UUID id) {
		return db.fetchExists(MESSAGE, of(userId).and(MESSAGE.ID.eq(id)));
	}

	public void markRead(UUID userId, UUID id) {
		markRead(of(userId).and(MESSAGE.ID.eq(id)));
	}

	public void markAllRead(UUID userId) {
		markRead(of(userId));
	}

	/** Also removes the push messages sent to this user. */
	public void deleteAll(UUID userId) {
		db.deleteFrom(MESSAGE).where(MESSAGE.USER_ID.eq(userId)).execute();
	}

	private void markRead(Condition which) {
		var now = OffsetDateTime.now();
		db.update(MESSAGE).set(MESSAGE.READ_AT, now).set(MESSAGE.UPDATED_AT, now)
				.where(which, MESSAGE.READ_AT.isNull()).execute();
	}

	private static Condition of(UUID userId) {
		return MESSAGE.CHANNEL.eq(Channel.IN_APP.name()).and(MESSAGE.USER_ID.eq(userId));
	}

}
