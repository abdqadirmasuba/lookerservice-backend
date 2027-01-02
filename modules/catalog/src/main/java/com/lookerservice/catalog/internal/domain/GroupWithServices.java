package com.lookerservice.catalog.internal.domain;

import java.util.List;

public record GroupWithServices(ServiceGroup group, List<ServiceWithSynonyms> services) {
}
