package com.lookerservice.media.models;

import java.util.UUID;

/**
 * What a file belongs to.
 *
 * @param type such as {@code provider}
 */
public record MediaOwner(String type, UUID id) {
}
