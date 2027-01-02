package com.lookerservice.offering.models;

import com.lookerservice.media.models.MediaDetails;

/** @param caption can be null */
public record PortfolioItem(MediaDetails file, String caption) {
}
