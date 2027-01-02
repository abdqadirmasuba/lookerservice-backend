package com.lookerservice.geo.internal.usecase;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.geo.internal.domain.Area;
import com.lookerservice.geo.internal.persistence.AreaRepository;
import com.lookerservice.geo.models.AreaDetails;

@Component
public class FindArea {

	private final AreaRepository areas;

	public FindArea(AreaRepository areas) {
		this.areas = areas;
	}

	public Optional<AreaDetails> execute(UUID areaId) {
		return areas.find(areaId).map(this::details);
	}

	private AreaDetails details(Area area) {
		var district = area.parentId() == null ? area : areas.find(area.parentId()).orElseThrow();
		return new AreaDetails(area.id(), area.level(), area.name(), district.id(), district.name(), area.centre(),
				area.active() && district.active());
	}

}
