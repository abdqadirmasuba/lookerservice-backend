package com.lookerservice.geo.internal.usecase;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.geo.internal.domain.Area;
import com.lookerservice.geo.internal.domain.Uganda;
import com.lookerservice.geo.internal.persistence.AreaRepository;
import com.lookerservice.geo.models.GeoPoint;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class ChangeArea {

	private final AreaRepository areas;
	private final AuditApi audit;

	public ChangeArea(AreaRepository areas, AuditApi audit) {
		this.areas = areas;
		this.audit = audit;
	}

	/** Places are switched off instead of deleted, because providers refer to them. */
	@Transactional
	public Area execute(UUID areaId, String name, GeoPoint centre, boolean active) {
		Uganda.checkContains(centre);
		var before = areas.find(areaId)
				.orElseThrow(() -> ApiException.notFound("area_not_found", "This place does not exist."));
		if (areas.findIdByName(before.parentId(), name.strip()).filter(id -> !id.equals(areaId)).isPresent()) {
			throw ApiException.conflict("area_exists", "There is already a place with this name here.");
		}
		areas.change(areaId, name.strip(), centre, active);
		var after = new Area(areaId, before.parentId(), before.level(), name.strip(), centre, active);
		audit.record("area.changed", "area", areaId, before, after);
		return after;
	}

}
