package com.lookerservice.geo.internal.usecase;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.geo.internal.domain.Area;
import com.lookerservice.geo.internal.domain.Uganda;
import com.lookerservice.geo.internal.persistence.AreaRepository;
import com.lookerservice.geo.models.AreaLevel;
import com.lookerservice.geo.models.GeoPoint;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class AddArea {

	private final AreaRepository areas;
	private final AuditApi audit;

	public AddArea(AreaRepository areas, AuditApi audit) {
		this.areas = areas;
		this.audit = audit;
	}

	/** @param districtId null to add a district */
	@Transactional
	public Area execute(UUID districtId, String name, GeoPoint centre) {
		Uganda.checkContains(centre);
		if (districtId != null
				&& areas.find(districtId).filter(parent -> parent.level() == AreaLevel.DISTRICT).isEmpty()) {
			throw ApiException.invalid("district_not_found", "This district does not exist.");
		}
		if (areas.findIdByName(districtId, name.strip()).isPresent()) {
			throw ApiException.conflict("area_exists", "There is already a place with this name here.");
		}
		var area = areas.add(districtId, districtId == null ? AreaLevel.DISTRICT : AreaLevel.AREA, name.strip(), centre);
		audit.record("area.added", "area", area.id(), null, area);
		return area;
	}

}
