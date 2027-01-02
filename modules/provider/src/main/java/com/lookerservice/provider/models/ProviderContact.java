package com.lookerservice.provider.models;

/** @param value a phone number such as +256700000000, an email address, or a link */
public record ProviderContact(ContactChannel channel, String value) {
}
