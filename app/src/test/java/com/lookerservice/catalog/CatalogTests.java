package com.lookerservice.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.lookerservice.IntegrationTest;
import com.lookerservice.catalog.models.ServiceMerged;
import com.lookerservice.catalog.models.ServiceRetired;
import com.lookerservice.platform.security.SecurityApi;

@IntegrationTest
@RecordApplicationEvents
class CatalogTests {

	private static final String SERVICES = "/api/admin/catalog/services";
	private static final String SUGGESTIONS = "/api/admin/catalog/suggestions";

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogApi catalog;

	@Autowired
	SecurityApi security;

	@Autowired
	ApplicationEvents events;

	@Test
	void visitorsSeeTheLaunchGroups() throws Exception {
		mvc.perform(get("/api/public/catalog")).andExpect(status().isOk())
				.andExpect(jsonPath("$[*].slug").value(hasItems("plumbing", "electronics-repair", "transport-and-deliveries", "mechanics")))
				.andExpect(jsonPath("$[0].services[?(@.slug == 'leak-repair')].synonyms[*]").value(hasItem("burst pipe")));
	}

	@Test
	void staffAddAndChangeServices() throws Exception {
		var group = group("Gardening & Lawns");
		assertThat(JsonPath.<String>read(group, "$.slug")).isEqualTo("gardening-lawns");
		String groupId = JsonPath.read(group, "$.id");
		admin(post("/api/admin/catalog/groups"), "{\"name\":\"gardening & lawns\",\"icon\":\"x\",\"sortOrder\":1}")
				.andExpect(jsonPath("$.code").value("group_exists"));

		var id = service(groupId, "Tree cutting");
		admin(post(SERVICES), serviceBody(groupId, "TREE CUTTING", false)).andExpect(jsonPath("$.code").value("service_exists"));
		admin(put(SERVICES + "/" + id), serviceBody(groupId, "Tree felling", true)).andExpect(status().isOk());
		var changed = catalog.findService(id).orElseThrow();
		assertThat(changed.name()).isEqualTo("Tree felling");
		assertThat(changed.slug()).isEqualTo("tree-cutting");
		assertThat(changed.permitRequired()).isTrue();
		assertThat(changed.groupName()).isEqualTo("Gardening & Lawns");

		// The name is free again, but its address is not.
		assertThat(catalog.findService(service(groupId, "Tree cutting")).orElseThrow().slug()).isEqualTo("tree-cutting-2");

		admin(put(SERVICES + "/" + id + "/synonyms"), "{\"synonyms\":[{\"term\":\" Logging \",\"language\":\"en\"},{\"term\":\"logging\",\"language\":\"en\"}]}")
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].term").value("logging"));
		admin(post(SERVICES), serviceBody(UUID.randomUUID().toString(), "Lost", false)).andExpect(jsonPath("$.code").value("group_not_found"));
		admin(post(SERVICES), serviceBody(groupId, "!!!", false)).andExpect(jsonPath("$.code").value("name_invalid"));
	}

	@Test
	void retiredServicesDisappearUntilRestored() throws Exception {
		var id = service(JsonPath.read(group("Gardening"), "$.id"), "Weeding");
		admin(post(SERVICES + "/" + id + "/retire"), "{}").andExpect(status().isNoContent());
		admin(post(SERVICES + "/" + id + "/retire"), "{}").andExpect(status().isNoContent());
		assertThat(events.stream(ServiceRetired.class)).containsExactly(new ServiceRetired(id));
		assertThat(catalog.findService(id).orElseThrow().active()).isFalse();
		mvc.perform(get("/api/public/catalog")).andExpect(jsonPath("$[?(@.name == 'Gardening')]").isEmpty());
		admin(post(SERVICES + "/" + id + "/restore"), "{}").andExpect(status().isNoContent());
		mvc.perform(get("/api/public/catalog")).andExpect(jsonPath("$[?(@.name == 'Gardening')].services[0].name").value("Weeding"));
	}

	@Test
	void mergingKeepsTheOldWordsAndFollowsEarlierMerges() throws Exception {
		String groupId = JsonPath.read(group("Gardening"), "$.id");
		var first = service(groupId, "Grass cutting");
		var second = service(groupId, "Lawn mowing");
		var last = service(groupId, "Lawn care");
		merge(first, second).andExpect(status().isNoContent());
		merge(second, last).andExpect(status().isNoContent());
		assertThat(events.stream(ServiceMerged.class)).containsExactly(new ServiceMerged(first, second), new ServiceMerged(second, last));
		assertThat(catalog.findServices(List.of(first, second))).hasSize(2)
				.allSatisfy(service -> assertThat(service.mergedIntoId()).isEqualTo(last));
		mvc.perform(get("/api/public/catalog")).andExpect(jsonPath("$[?(@.name == 'Gardening')].services[*].synonyms[*]")
				.value(hasItems("grass cutting", "lawn mowing")));

		merge(first, last).andExpect(jsonPath("$.code").value("service_not_active"));
		merge(last, first).andExpect(jsonPath("$.code").value("service_not_active"));
		merge(last, last).andExpect(jsonPath("$.code").value("same_service"));
		admin(post(SERVICES + "/" + first + "/restore"), "{}").andExpect(jsonPath("$.code").value("service_merged"));
	}

	@Test
	void staffDecideAboutSuggestions() throws Exception {
		String groupId = JsonPath.read(group("Gardening"), "$.id");
		var provider = UUID.randomUUID();
		var approved = catalog.suggestService(provider, " tree planting ");
		assertThat(catalog.suggestService(provider, "Tree Planting")).isEqualTo(approved);
		admin(get(SUGGESTIONS), "").andExpect(jsonPath("$[*].id").value(hasItem(approved.toString())));

		var response = admin(post(SUGGESTIONS + "/" + approved + "/approve"), serviceBody(groupId, "Tree planting", false))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		var service = UUID.fromString(JsonPath.read(response, "$.id"));
		admin(post(SUGGESTIONS + "/" + approved + "/reject"), "{}").andExpect(jsonPath("$.code").value("already_decided"));

		var merged = catalog.suggestService(provider, "Seedlings");
		admin(post(SUGGESTIONS + "/" + merged + "/merge"), "{\"serviceId\":\"" + service + "\"}").andExpect(status().isNoContent());
		mvc.perform(get("/api/public/catalog")).andExpect(jsonPath("$[?(@.name == 'Gardening')].services[0].synonyms[0]").value("seedlings"));

		var rejected = catalog.suggestService(provider, "Nonsense");
		admin(post(SUGGESTIONS + "/" + rejected + "/reject"), "{}").andExpect(status().isNoContent());
		admin(get(SUGGESTIONS).param("status", "REJECTED"), "").andExpect(jsonPath("$[*].id").value(hasItem(rejected.toString())));
	}

	@Test
	void reviewersDecideSuggestionsButDoNotEditTheCatalog() throws Exception {
		var reviewer = security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(), Set.of("suggestions.decide")).value();
		mvc.perform(get(SUGGESTIONS).header("Authorization", "Bearer " + reviewer)).andExpect(status().isOk());
		mvc.perform(get("/api/admin/catalog").header("Authorization", "Bearer " + reviewer)).andExpect(status().isOk());
		mvc.perform(post(SERVICES + "/" + UUID.randomUUID() + "/retire").header("Authorization", "Bearer " + reviewer))
				.andExpect(status().isForbidden());
	}

	private String group(String name) throws Exception {
		return admin(post("/api/admin/catalog/groups"), "{\"name\":\"%s\",\"icon\":\"garden\",\"sortOrder\":90}".formatted(name))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
	}

	private UUID service(String groupId, String name) throws Exception {
		var response = admin(post(SERVICES), serviceBody(groupId, name, false)).andExpect(status().isCreated());
		return UUID.fromString(JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.id"));
	}

	private static String serviceBody(String groupId, String name, boolean permitRequired) {
		return "{\"groupId\":\"%s\",\"name\":\"%s\",\"permitRequired\":%s}".formatted(groupId, name, permitRequired);
	}

	private ResultActions merge(UUID from, UUID into) throws Exception {
		return admin(post(SERVICES + "/" + from + "/merge"), "{\"serviceId\":\"" + into + "\"}");
	}

	private ResultActions admin(MockHttpServletRequestBuilder request, String body) throws Exception {
		var token = security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(), Set.of("catalog.write", "suggestions.decide")).value();
		return mvc.perform(request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body));
	}

}
