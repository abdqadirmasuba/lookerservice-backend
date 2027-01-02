package com.lookerservice.provider.models;

/** How far the review of a provider or company is. */
public enum ReviewStatus {

	DRAFT, IN_REVIEW, CHANGES_REQUESTED, APPROVED, REJECTED;

	public boolean canBecome(ReviewStatus next) {
		return switch (this) {
			case DRAFT, CHANGES_REQUESTED -> next == IN_REVIEW;
			case IN_REVIEW -> next == APPROVED || next == CHANGES_REQUESTED || next == REJECTED;
			case APPROVED, REJECTED -> false;
		};
	}

}
