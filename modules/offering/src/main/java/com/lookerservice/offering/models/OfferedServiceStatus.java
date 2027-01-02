package com.lookerservice.offering.models;

/** Whether clients see a service on the page of a listed provider, and why not. */
public enum OfferedServiceStatus {
	VISIBLE,
	/** The owner does not offer it at the moment. */
	SWITCHED_OFF,
	/** It needs a trade permit, and staff did not check one yet. */
	WAITING_FOR_PERMIT, PERMIT_REFUSED,
	/** The community no longer lists this service. */
	RETIRED
}
