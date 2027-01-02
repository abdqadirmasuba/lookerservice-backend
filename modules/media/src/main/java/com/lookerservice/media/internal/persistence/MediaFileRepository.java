package com.lookerservice.media.internal.persistence;

import static com.lookerservice.media.internal.persistence.db.Tables.MEDIA_FILE;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.media.internal.domain.MediaFile;
import com.lookerservice.media.internal.domain.MediaStatus;
import com.lookerservice.media.internal.persistence.db.tables.records.MediaFileRecord;
import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.media.models.MediaPurpose;

@Repository
public class MediaFileRepository {

	private final DSLContext db;

	public MediaFileRepository(DSLContext db) {
		this.db = db;
	}

	public void addPending(UUID id, UUID uploadedBy, MediaPurpose purpose, String storageKey, FileFacts expected) {
		db.insertInto(MEDIA_FILE)
				.set(MEDIA_FILE.ID, id)
				.set(MEDIA_FILE.UPLOADED_BY, uploadedBy)
				.set(MEDIA_FILE.PURPOSE, purpose.name())
				.set(MEDIA_FILE.KIND, purpose.kind().name())
				.set(MEDIA_FILE.STATUS, MediaStatus.PENDING.name())
				.set(MEDIA_FILE.STORAGE_KEY, storageKey)
				.set(MEDIA_FILE.CONTENT_TYPE, expected.type().contentType())
				.set(MEDIA_FILE.SIZE_BYTES, expected.sizeBytes())
				.execute();
	}

	public Optional<MediaFile> find(UUID id) {
		return db.selectFrom(MEDIA_FILE).where(MEDIA_FILE.ID.eq(id)).fetchOptional(MediaFileRepository::toFile);
	}

	public List<MediaFile> findReady(Collection<UUID> ids) {
		return db.selectFrom(MEDIA_FILE).where(MEDIA_FILE.ID.in(ids), isReady()).fetch(MediaFileRepository::toFile);
	}

	/** @return false when the file was not waiting any more */
	public boolean markReady(UUID id, FileFacts facts) {
		return db.update(MEDIA_FILE)
				.set(MEDIA_FILE.STATUS, MediaStatus.READY.name())
				.set(MEDIA_FILE.CONTENT_TYPE, facts.type().contentType())
				.set(MEDIA_FILE.SIZE_BYTES, facts.sizeBytes())
				.set(MEDIA_FILE.WIDTH, facts.width())
				.set(MEDIA_FILE.HEIGHT, facts.height())
				.set(MEDIA_FILE.DURATION_SECONDS, facts.durationSeconds())
				.set(MEDIA_FILE.UPDATED_AT, OffsetDateTime.now())
				.where(MEDIA_FILE.ID.eq(id), MEDIA_FILE.STATUS.eq(MediaStatus.PENDING.name()))
				.execute() == 1;
	}

	/** @return false when the file is not ready, or is already used. One statement, so only one owner can win. */
	public boolean attach(UUID id, MediaOwner owner) {
		return db.update(MEDIA_FILE)
				.set(MEDIA_FILE.OWNER_TYPE, owner.type())
				.set(MEDIA_FILE.OWNER_ID, owner.id())
				.set(MEDIA_FILE.UPDATED_AT, OffsetDateTime.now())
				.where(MEDIA_FILE.ID.eq(id), isReady(), MEDIA_FILE.OWNER_ID.isNull())
				.execute() == 1;
	}

	public void markDeleted(UUID id) {
		db.update(MEDIA_FILE)
				.set(MEDIA_FILE.STATUS, MediaStatus.DELETED.name())
				.set(MEDIA_FILE.UPDATED_AT, OffsetDateTime.now())
				.where(MEDIA_FILE.ID.eq(id)).execute();
	}

	/** Files that were uploaded, or only announced, and then never used. */
	public void markUnusedDeleted(OffsetDateTime createdBefore) {
		db.update(MEDIA_FILE)
				.set(MEDIA_FILE.STATUS, MediaStatus.DELETED.name())
				.set(MEDIA_FILE.UPDATED_AT, OffsetDateTime.now())
				.where(MEDIA_FILE.OWNER_ID.isNull(), MEDIA_FILE.CREATED_AT.lt(createdBefore),
						MEDIA_FILE.STATUS.ne(MediaStatus.DELETED.name()))
				.execute();
	}

	/** The ones that wait longest come first. */
	public List<MediaFile> findDeleted(int limit) {
		return db.selectFrom(MEDIA_FILE).where(MEDIA_FILE.STATUS.eq(MediaStatus.DELETED.name()))
				.orderBy(MEDIA_FILE.UPDATED_AT).limit(limit).fetch(MediaFileRepository::toFile);
	}

	public void forget(UUID id) {
		db.deleteFrom(MEDIA_FILE).where(MEDIA_FILE.ID.eq(id)).execute();
	}

	private static org.jooq.Condition isReady() {
		return MEDIA_FILE.STATUS.eq(MediaStatus.READY.name());
	}

	private static MediaFile toFile(MediaFileRecord row) {
		var facts = new FileFacts(FileType.of(row.getContentType()).orElseThrow(), row.getSizeBytes(), row.getWidth(),
				row.getHeight(), row.getDurationSeconds());
		var owner = row.getOwnerId() == null ? null : new MediaOwner(row.getOwnerType(), row.getOwnerId());
		return new MediaFile(row.getId(), row.getUploadedBy(), MediaPurpose.valueOf(row.getPurpose()),
				MediaStatus.valueOf(row.getStatus()), row.getStorageKey(), facts, owner);
	}

}
