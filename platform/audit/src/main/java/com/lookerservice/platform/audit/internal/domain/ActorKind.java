package com.lookerservice.platform.audit.internal.domain;

/** VISITOR is a request without sign-in; SYSTEM is work the app does by itself. */
public enum ActorKind {
	USER, STAFF, VISITOR, SYSTEM
}
