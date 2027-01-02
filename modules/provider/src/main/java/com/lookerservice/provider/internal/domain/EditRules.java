package com.lookerservice.provider.internal.domain;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.models.ReviewStatus;

/** What the owner may change, and when that needs a review first. */
public final class EditRules {

	private EditRules() {
	}

	public static void checkEditable(ReviewStatus status) {
		if (status == ReviewStatus.REJECTED) {
			throw ApiException.conflict("rejected", "This registration was not accepted, so it cannot change.");
		}
	}

	/** For a name or place. During a review it stays as the reviewer sees it. After approval it waits for a review. */
	public static boolean needsReview(ReviewStatus status) {
		checkEditable(status);
		if (status == ReviewStatus.IN_REVIEW) {
			throw ApiException.conflict("in_review", "The name and location cannot change during the review.");
		}
		return status == ReviewStatus.APPROVED;
	}

}
