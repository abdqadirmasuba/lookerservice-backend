package com.lookerservice.offering.internal.domain;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import com.lookerservice.offering.models.Price;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.models.HiddenPhoneNumber;

/** What the owner says about a service, cleaned up. */
public record ServiceEdit(String description, Price price, boolean active, List<PortfolioEntry> portfolio) {

	private static final int MOST_VIDEOS = 2;

	public ServiceEdit {
		description = description == null || description.isBlank() ? null : description.strip();
		PriceRules.check(price);
		if (portfolio.stream().map(PortfolioEntry::mediaId).distinct().count() != portfolio.size()) {
			throw ApiException.invalid("media_twice", "Each photo or video can be in the list once.");
		}
		if (portfolio.stream().filter(entry -> entry.kind() == PortfolioKind.VIDEO).count() > MOST_VIDEOS) {
			throw ApiException.invalid("too_many_videos", "A service can have at most " + MOST_VIDEOS + " videos.");
		}
	}

	public List<SavedItem> items() {
		return portfolio.stream().map(entry -> new SavedItem(entry.mediaId(), entry.caption())).toList();
	}

	/** The description and captions, which everyone can read. */
	public List<String> texts() {
		return texts(description, items());
	}

	public static List<String> texts(String description, List<SavedItem> items) {
		return Stream.concat(Stream.of(description == null ? "" : description), items.stream().map(SavedItem::caption))
				.filter(Objects::nonNull).toList();
	}

	public boolean hasPhoneNumber() {
		return texts().stream().anyMatch(HiddenPhoneNumber::isIn);
	}

}
