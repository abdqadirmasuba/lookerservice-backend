package com.lookerservice.identity.internal.domain;

/** Who Google says this is. The names can be null. */
public record GoogleProfile(String googleId, Contact email, String firstName, String lastName) {
}
