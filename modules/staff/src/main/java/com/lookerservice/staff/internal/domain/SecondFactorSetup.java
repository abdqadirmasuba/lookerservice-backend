package com.lookerservice.staff.internal.domain;

/** What the setup page shows. The secret is for typing by hand; the URI is for a QR code. */
public record SecondFactorSetup(String name, String email, String secret, String uri) {
}
