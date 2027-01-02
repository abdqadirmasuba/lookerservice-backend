package com.lookerservice.catalog.internal.persistence;

import static com.lookerservice.catalog.internal.persistence.db.Tables.SERVICE_SYNONYM;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.catalog.internal.domain.Synonym;

@Repository
public class SynonymRepository {

	private final DSLContext db;

	public SynonymRepository(DSLContext db) {
		this.db = db;
	}

	public Map<UUID, List<Synonym>> findAll() {
		return db.selectFrom(SERVICE_SYNONYM).orderBy(SERVICE_SYNONYM.TERM).fetchGroups(SERVICE_SYNONYM.SERVICE_ID,
				row -> new Synonym(row.getTerm(), row.getLanguage()));
	}

	public List<Synonym> find(UUID serviceId) {
		return db.selectFrom(SERVICE_SYNONYM).where(SERVICE_SYNONYM.SERVICE_ID.eq(serviceId)).orderBy(SERVICE_SYNONYM.TERM)
				.fetch(row -> new Synonym(row.getTerm(), row.getLanguage()));
	}

	/** Skips words the service already has. */
	public void add(UUID serviceId, Collection<Synonym> synonyms) {
		for (var synonym : synonyms) {
			db.insertInto(SERVICE_SYNONYM)
					.set(SERVICE_SYNONYM.SERVICE_ID, serviceId)
					.set(SERVICE_SYNONYM.TERM, synonym.term())
					.set(SERVICE_SYNONYM.LANGUAGE, synonym.language())
					.onConflictDoNothing().execute();
		}
	}

	public void deleteAll(UUID serviceId) {
		db.deleteFrom(SERVICE_SYNONYM).where(SERVICE_SYNONYM.SERVICE_ID.eq(serviceId)).execute();
	}

}
