package com.lookerservice.platform.security.models;

/**
 * Something staff may be allowed to do. Declare one as a bean and check it with
 * {@code @PreAuthorize("hasAuthority('catalog.write')")}; it then appears in the list staff choose from for a role.
 */
public record Permission(String code, String description) {
}
