package com.lookerservice.platform.audit.internal.persistence;

import static com.lookerservice.platform.audit.internal.persistence.db.Tables.ENTRY;

import java.util.List;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.JSONB;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import com.lookerservice.platform.audit.internal.domain.Actor;
import com.lookerservice.platform.audit.internal.domain.ActorKind;
import com.lookerservice.platform.audit.internal.domain.AuditEntry;
import com.lookerservice.platform.audit.internal.domain.AuditFilter;
import com.lookerservice.platform.audit.internal.persistence.db.tables.records.EntryRecord;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class AuditRepository {

	private final DSLContext db;
	private final JsonMapper json;

	public AuditRepository(DSLContext db, JsonMapper json) {
		this.db = db;
		this.json = json;
	}

	public void add(Actor actor, String action, String targetType, String targetId, Object before, Object after) {
		db.insertInto(ENTRY)
				.set(ENTRY.ACTOR_KIND, actor.kind().name())
				.set(ENTRY.ACTOR_ID, actor.id())
				.set(ENTRY.ACTION, action)
				.set(ENTRY.TARGET_TYPE, targetType)
				.set(ENTRY.TARGET_ID, targetId)
				.set(ENTRY.BEFORE_VALUE, write(before))
				.set(ENTRY.AFTER_VALUE, write(after))
				.set(ENTRY.IP, actor.ip())
				.execute();
	}

	/** Newest first. */
	public List<AuditEntry> search(AuditFilter filter, int page, int size) {
		return db.selectFrom(ENTRY).where(matches(filter))
				.orderBy(ENTRY.CREATED_AT.desc(), ENTRY.ID.desc())
				.limit(size).offset((long) page * size)
				.fetch(this::toEntry);
	}

	private static Condition matches(AuditFilter filter) {
		var matches = DSL.noCondition();
		if (filter.actorId() != null) {
			matches = matches.and(ENTRY.ACTOR_ID.eq(filter.actorId()));
		}
		if (filter.action() != null) {
			matches = matches.and(ENTRY.ACTION.eq(filter.action()));
		}
		if (filter.targetType() != null) {
			matches = matches.and(ENTRY.TARGET_TYPE.eq(filter.targetType()));
		}
		if (filter.targetId() != null) {
			matches = matches.and(ENTRY.TARGET_ID.eq(filter.targetId()));
		}
		if (filter.from() != null) {
			matches = matches.and(ENTRY.CREATED_AT.ge(filter.from()));
		}
		if (filter.to() != null) {
			matches = matches.and(ENTRY.CREATED_AT.lt(filter.to()));
		}
		return matches;
	}

	private AuditEntry toEntry(EntryRecord row) {
		return new AuditEntry(row.getId(), ActorKind.valueOf(row.getActorKind()), row.getActorId(), row.getAction(),
				row.getTargetType(), row.getTargetId(), read(row.getBeforeValue()), read(row.getAfterValue()),
				row.getIp(), row.getCreatedAt());
	}

	private JSONB write(Object value) {
		return value == null ? null : JSONB.valueOf(json.writeValueAsString(value));
	}

	private JsonNode read(JSONB value) {
		return value == null ? null : json.readTree(value.data());
	}

}
