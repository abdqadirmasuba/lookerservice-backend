package com.lookerservice.geo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.lookerservice.IntegrationTest;
import com.lookerservice.geo.models.GeoPoint;
import com.lookerservice.platform.security.SecurityApi;

@IntegrationTest
class GeoTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	GeoApi geo;

	@Autowired
	SecurityApi security;

	@Test
	void visitorsSeeTheLaunchDistricts() throws Exception {
		mvc.perform(get("/api/public/geo/districts")).andExpect(status().isOk())
				.andExpect(jsonPath("$[*].name").value(hasItems("Kampala", "Wakiso", "Mukono", "Jinja")))
				.andExpect(jsonPath("$[?(@.name == 'Wakiso')].areas[*].name").value(hasItem("Entebbe")));
	}

	@Test
	void aPinFindsTheNearestArea() throws Exception {
		var ntinda = geo.findNearestArea(new GeoPoint(0.3545, 32.6125)).orElseThrow();
		assertThat(ntinda.name()).isEqualTo("Ntinda");
		assertThat(ntinda.districtName()).isEqualTo("Kampala");
		assertThat(geo.findArea(ntinda.id())).contains(ntinda);

		pin("0.0570", "32.4640").andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Entebbe"));
		pin("3.0200", "30.9100").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("area_not_covered"));
		pin("500", "32").andExpect(status().isBadRequest());
	}

	@Test
	void distancesAreRight() {
		// Kampala to Entebbe town is about 32 km in a straight line.
		assertThat(new GeoPoint(0.3163, 32.5822).distanceKm(new GeoPoint(0.0560, 32.4630))).isBetween(30.0, 34.0);
	}

	@Test
	void staffAddAndSwitchOffPlaces() throws Exception {
		var district = admin(post("/api/admin/places"), body(null, "Testland", 1.5, 33.5)).andExpect(status().isCreated());
		String districtId = JsonPath.read(district.andReturn().getResponse().getContentAsString(), "$.id");
		var area = admin(post("/api/admin/places"), body(districtId, "Testville", 1.5, 33.5)).andExpect(status().isCreated());
		var areaId = UUID.fromString(JsonPath.read(area.andReturn().getResponse().getContentAsString(), "$.id"));
		assertThat(geo.findNearestArea(new GeoPoint(1.51, 33.5)).orElseThrow().id()).isEqualTo(areaId);

		admin(post("/api/admin/places"), body(districtId, "TESTVILLE", 1.5, 33.5)).andExpect(jsonPath("$.code").value("area_exists"));
		admin(post("/api/admin/places"), body(null, "testland", 1.5, 33.5)).andExpect(jsonPath("$.code").value("area_exists"));
		admin(post("/api/admin/places"), body(areaId.toString(), "Too deep", 1.5, 33.5)).andExpect(jsonPath("$.code").value("district_not_found"));
		admin(post("/api/admin/places"), body(districtId, "Swapped", 33.5, 1.5)).andExpect(jsonPath("$.code").value("outside_uganda"));

		admin(put("/api/admin/places/" + districtId), "{\"name\":\"Testland\",\"latitude\":1.5,\"longitude\":33.5,\"active\":false}")
				.andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
		assertThat(geo.findNearestArea(new GeoPoint(1.51, 33.5))).isEmpty();
		assertThat(geo.findArea(areaId).orElseThrow().active()).isFalse();
		mvc.perform(get("/api/public/geo/districts")).andExpect(jsonPath("$[?(@.name == 'Testland')]").isEmpty());
		admin(get("/api/admin/places"), "").andExpect(jsonPath("$[?(@.name == 'Testland')].areas[0].name").value("Testville"));
	}

	@Test
	void placesNeedThePermission() throws Exception {
		var other = security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(), Set.of("catalog.write")).value();
		mvc.perform(get("/api/admin/places").header("Authorization", "Bearer " + other)).andExpect(status().isForbidden());
	}

	private ResultActions pin(String latitude, String longitude) throws Exception {
		return mvc.perform(post("/api/public/geo/nearest-area").contentType(MediaType.APPLICATION_JSON)
				.content("{\"latitude\":" + latitude + ",\"longitude\":" + longitude + "}"));
	}

	private static String body(String districtId, String name, double latitude, double longitude) {
		return "{\"districtId\":%s,\"name\":\"%s\",\"latitude\":%s,\"longitude\":%s}"
				.formatted(districtId == null ? null : "\"" + districtId + "\"", name, latitude, longitude);
	}

	private ResultActions admin(MockHttpServletRequestBuilder request, String body) throws Exception {
		var token = security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(), Set.of("places.write")).value();
		return mvc.perform(request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body));
	}

}
