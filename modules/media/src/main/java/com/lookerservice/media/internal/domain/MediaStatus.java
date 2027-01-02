package com.lookerservice.media.internal.domain;

public enum MediaStatus {
	/** Waiting for the upload to finish and be checked. */
	PENDING,
	READY,
	/** Hidden, and waiting to be deleted from the storage. */
	DELETED
}
