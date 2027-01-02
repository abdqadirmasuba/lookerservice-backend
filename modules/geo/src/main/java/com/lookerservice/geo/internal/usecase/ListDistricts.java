package com.lookerservice.geo.internal.usecase;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lookerservice.geo.internal.domain.District;
import com.lookerservice.geo.internal.persistence.AreaRepository;
import com.lookerservice.geo.models.AreaLevel;

@Component
public class ListDistricts {

	private final AreaRepository areas;

	public ListDistricts(AreaRepository areas) {
		this.areas = areas;
	}

	/** @param includeInactive only staff see districts and areas that are switched off */
	public List<District> execute(boolean includeInactive) {
		var shown = areas.findAll().stream().filter(area -> includeInactive || area.active()).toList();
		return shown.stream().filter(area -> area.level() == AreaLevel.DISTRICT)
				.map(district -> new District(district,
						shown.stream().filter(area -> district.id().equals(area.parentId())).toList()))
				.toList();
	}

}
