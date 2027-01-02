package com.lookerservice.media.internal.domain;

import java.util.UUID;

public record StartedUpload(UUID mediaId, UploadLink link) {
}
