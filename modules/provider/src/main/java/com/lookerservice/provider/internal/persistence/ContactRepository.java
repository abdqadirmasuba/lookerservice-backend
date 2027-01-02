package com.lookerservice.provider.internal.persistence;

import static com.lookerservice.provider.internal.persistence.db.Tables.CONTACT;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.provider.models.ContactChannel;
import com.lookerservice.provider.models.ProviderContact;

@Repository
public class ContactRepository {

	private final DSLContext db;

	public ContactRepository(DSLContext db) {
		this.db = db;
	}

	/** In the order the owner chose. Leaves out providers without any. */
	public Map<UUID, List<ProviderContact>> find(Collection<UUID> providerIds) {
		return db.selectFrom(CONTACT).where(CONTACT.PROVIDER_ID.in(providerIds)).orderBy(CONTACT.SORT_ORDER)
				.fetchGroups(CONTACT.PROVIDER_ID,
						row -> new ProviderContact(ContactChannel.valueOf(row.getChannel()), row.getValue()));
	}

	public List<ProviderContact> find(UUID providerId) {
		return find(List.of(providerId)).getOrDefault(providerId, List.of());
	}

	/** Replaces all contacts. */
	public void save(UUID providerId, List<ProviderContact> contacts) {
		delete(providerId);
		db.batchInsert(IntStream.range(0, contacts.size()).mapToObj(i -> {
			var row = db.newRecord(CONTACT);
			row.setProviderId(providerId);
			row.setSortOrder(i);
			row.setChannel(contacts.get(i).channel().name());
			row.setValue(contacts.get(i).value());
			return row;
		}).toList()).execute();
	}

	public void delete(UUID providerId) {
		db.deleteFrom(CONTACT).where(CONTACT.PROVIDER_ID.eq(providerId)).execute();
	}

}
