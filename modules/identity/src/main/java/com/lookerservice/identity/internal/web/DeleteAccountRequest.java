package com.lookerservice.identity.internal.web;

/** One of the two: the password, or a new Google ID token for someone without a password. */
record DeleteAccountRequest(String password, String googleIdToken) {
}
