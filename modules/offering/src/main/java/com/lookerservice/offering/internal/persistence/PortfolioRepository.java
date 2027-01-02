package com.lookerservice.offering.internal.persistence;

import static com.lookerservice.offering.internal.persistence.db.Tables.PORTFOLIO_ITEM;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.offering.internal.domain.SavedItem;

@Repository
public class PortfolioRepository {

	private final DSLContext db;

	public PortfolioRepository(DSLContext db) {
		this.db = db;
	}

	/** By offered service. Leaves out those without any. */
	public Map<UUID, List<SavedItem>> find(Collection<UUID> offeredServiceIds) {
		return db.selectFrom(PORTFOLIO_ITEM).where(PORTFOLIO_ITEM.PROVIDER_SERVICE_ID.in(offeredServiceIds))
				.orderBy(PORTFOLIO_ITEM.SORT_ORDER)
				.fetchGroups(PORTFOLIO_ITEM.PROVIDER_SERVICE_ID, row -> new SavedItem(row.getMediaId(), row.getCaption()));
	}

	public List<SavedItem> find(UUID offeredServiceId) {
		return find(List.of(offeredServiceId)).getOrDefault(offeredServiceId, List.of());
	}

	/** Replaces all items. */
	public void save(UUID offeredServiceId, List<SavedItem> items) {
		db.deleteFrom(PORTFOLIO_ITEM).where(PORTFOLIO_ITEM.PROVIDER_SERVICE_ID.eq(offeredServiceId)).execute();
		db.batchInsert(IntStream.range(0, items.size()).mapToObj(i -> {
			var row = db.newRecord(PORTFOLIO_ITEM);
			row.setMediaId(items.get(i).mediaId());
			row.setProviderServiceId(offeredServiceId);
			row.setCaption(items.get(i).caption());
			row.setSortOrder(i);
			return row;
		}).toList()).execute();
	}

}
