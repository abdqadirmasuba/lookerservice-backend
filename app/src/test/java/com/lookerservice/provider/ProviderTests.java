package com.lookerservice.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.jayway.jsonpath.JsonPath;
import com.lookerservice.IntegrationTest;
import com.lookerservice.TestStorage;
import com.lookerservice.identity.models.UserDeleted;
import com.lookerservice.media.MediaApi;
import com.lookerservice.membership.MembershipApi;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.provider.internal.usecase.listing.CloseProfile;
import com.lookerservice.provider.models.ChangeRequested;
import com.lookerservice.provider.models.HoldType;
import com.lookerservice.provider.models.ListingStatus;
import com.lookerservice.provider.models.ProviderClosed;
import com.lookerservice.provider.models.ProviderHidden;
import com.lookerservice.provider.models.ProviderListed;
import com.lookerservice.provider.models.ProviderUpdated;

@IntegrationTest
@RecordApplicationEvents
class ProviderTests {

	private static final String HOURS = "{\"days\":[{\"day\":\"MONDAY\",\"opensAt\":\"08:00\",\"closesAt\":\"17:30\"},{\"day\":\"SUNDAY\",\"byAppointment\":true}]}";
	private static final String CONTACTS = "{\"contacts\":[{\"channel\":\"PHONE\",\"value\":\"0700 123 456\"},{\"channel\":\"FACEBOOK\",\"value\":\"facebook.com/kato\"}]}";

	/** Unlikely to be taken by data that is already in the test database. */
	private final String name = "Kato " + UUID.randomUUID().toString().substring(0, 8);
	private final String slug = name.toLowerCase().replace(' ', '-');
	private UUID user;
	private UUID area;
	private UUID otherArea;

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	SecurityApi security;

	@Autowired
	ProviderApi providers;

	@Autowired
	MembershipApi membership;

	@Autowired
	MediaApi media;

	@Autowired
	TestStorage.InMemory storage;

	@Autowired
	CloseProfile closeProfile;

	@Autowired
	ApplicationEvents events;

	@Autowired
	ApplicationEventPublisher publisher;

	@Autowired
	TransactionTemplate transaction;

	@BeforeEach
	void prepare() {
		user = addUser("Kato");
		var areas = jdbc.sql("select id from geo.area where \"level\" = 'AREA' order by name limit 2").query(UUID.class).list();
		area = areas.get(0);
		otherArea = areas.get(1);
	}

	@Test
	void anIndividualRegistersStepByStep() throws Exception {
		jdbc.sql("update identity.\"user\" set last_name = null where id = ?").param(user).update();
		register("INDIVIDUAL", name).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("full_name_needed"));
		send(get("/api/providers/mine"), "").andExpect(status().isOk()).andExpect(jsonPath("$.providers").isEmpty());
		jdbc.sql("update identity.\"user\" set last_name = 'Okello' where id = ?").param(user).update();

		var id = providerId(register("INDIVIDUAL", "  " + name + " ").andExpect(status().isCreated())
				.andExpect(jsonPath("$.providers[0].details.name").value(name))
				.andExpect(jsonPath("$.providers[0].details.status").value("DRAFT"))
				.andExpect(jsonPath("$.providers[0].missing.length()").value(4)));
		var profile = ProfileRef.provider(id);
		refused("profile_incomplete", () -> providers.submit(profile));
		fill(id);
		send(get("/api/providers/mine"), "").andExpect(jsonPath("$.providers[0].missing").isEmpty())
				.andExpect(jsonPath("$.providers[0].contacts[0].value").value("+256700123456"))
				.andExpect(jsonPath("$.providers[0].details.hours[0].opensAt").value("08:00"));
		send(get("/api/providers/" + id + "/preview"), "").andExpect(status().isOk()).andExpect(jsonPath("$.name").value(name));
		page(slug).andExpect(status().isNotFound());

		refused("status_conflict", () -> providers.approve(profile));
		providers.submit(profile);
		providers.requestChanges(profile);
		providers.submit(profile);
		page(slug).andExpect(status().isNotFound());
		providers.approve(profile);
		assertThat(events.stream(ProviderListed.class)).containsExactly(new ProviderListed(id));
		page(slug).andExpect(status().isOk()).andExpect(jsonPath("$.contactChannels").value(hasItem("PHONE")))
				.andExpect(jsonPath("$.contactChannels.length()").value(2)).andExpect(jsonPath("$.area").isNotEmpty())
				.andExpect(jsonPath("$.address").isEmpty()).andExpect(jsonPath("$.pin").isEmpty())
				.andExpect(content().string(not(containsString("700123456")))).andExpect(content().string(not(containsString("facebook.com"))));
	}

	@Test
	void aCompanyStartsWithItsFirstBusinessAndBothAreReviewed() throws Exception {
		var answer = send(post("/api/providers"), "{\"kind\":\"COMPANY\",\"name\":\"%s\",\"about\":\"We fix\"}".formatted(name))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.company.missing[0]").value("LEGAL_NAME"))
				.andExpect(jsonPath("$.providers.length()").value(1)).andExpect(jsonPath("$.providers[0].details.name").value(name))
				.andExpect(jsonPath("$.providers[0].details.kind").value("BUSINESS")).andReturn().getResponse().getContentAsString();
		var companyId = UUID.fromString(JsonPath.read(answer, "$.company.details.id"));
		var id = UUID.fromString(JsonPath.read(answer, "$.providers[0].details.id"));
		var company = ProfileRef.company(companyId);
		refused("profile_incomplete", () -> providers.submit(company));
		saveCompany(companyId, name, "Secret Holdings Ltd").andExpect(status().isOk());
		fill(id);

		approve(ProfileRef.provider(id));
		assertThat(providers.findProvider(id).orElseThrow().isListed()).isFalse();
		page(slug).andExpect(status().isNotFound());
		companyPage().andExpect(status().isNotFound());
		approve(company);
		assertThat(events.stream(ProviderListed.class)).containsExactly(new ProviderListed(id));
		page(slug).andExpect(jsonPath("$.company.slug").value(slug)).andExpect(jsonPath("$.address").value("Plot 4"))
				.andExpect(jsonPath("$.pin.latitude").isNumber());
		companyPage().andExpect(status().isOk()).andExpect(jsonPath("$.businesses[0].slug").value(slug))
				.andExpect(content().string(not(containsString("Secret"))));

		saveCompany(companyId, name + " Group", "Secret Holdings Ltd").andExpect(jsonPath("$.requestedChange.name").value(name + " Group"))
				.andExpect(jsonPath("$.details.brandName").value(name));
		saveCompany(companyId, name, "Other Ltd").andExpect(jsonPath("$.requestedChange.name").value(name + " Group"))
				.andExpect(jsonPath("$.requestedChange.legalName").value("Other Ltd"));
		providers.approveChange(company, providers.findRequestedChange(company).orElseThrow().id());
		assertThat(providers.findCompany(companyId).orElseThrow().legalName()).isEqualTo("Other Ltd");
		companyPage().andExpect(jsonPath("$.name").value(name + " Group"));

		providers.placeHold(id, HoldType.SUSPENDED, "Test");
		companyPage().andExpect(status().isNotFound());
	}

	@Test
	void aNewNameOrPlaceWaitsForAReview() throws Exception {
		var id = filled("BUSINESS");
		var profile = ProfileRef.provider(id);
		providers.submit(profile);
		introduce(id, "New name", "Still fine").andExpect(jsonPath("$.code").value("in_review"));
		locate(id, otherArea, "Plot 9", 5).andExpect(jsonPath("$.code").value("in_review"));
		introduce(id, name, "Changed during the review").andExpect(status().isOk());
		providers.approve(profile);

		introduce(id, "New name", "Live at once").andExpect(status().isOk()).andExpect(jsonPath("$.details.name").value(name))
				.andExpect(jsonPath("$.requestedChange.name").value("New name"));
		var seen = providers.findRequestedChange(profile).orElseThrow().id();
		locate(id, otherArea, "Plot 9", 7).andExpect(jsonPath("$.requestedChange.name").value("New name"))
				.andExpect(jsonPath("$.requestedChange.areaId").value(otherArea.toString()));
		page(slug).andExpect(jsonPath("$.name").value(name)).andExpect(jsonPath("$.about").value("Live at once"))
				.andExpect(jsonPath("$.address").value("Plot 4")).andExpect(jsonPath("$.travelRadiusKm").value(7));
		assertThat(events.stream(ProviderUpdated.class)).isNotEmpty();
		assertThat(events.stream(ChangeRequested.class)).hasSize(2);

		refused("change_outdated", () -> providers.approveChange(profile, seen));
		providers.approveChange(profile, providers.findRequestedChange(profile).orElseThrow().id());
		page(slug).andExpect(jsonPath("$.name").value("New name")).andExpect(jsonPath("$.address").value("Plot 9"))
				.andExpect(jsonPath("$.travelRadiusKm").value(7));
		assertThat(providers.findRequestedChange(profile)).isEmpty();

		introduce(id, "Third name", "x");
		providers.refuseChange(profile, providers.findRequestedChange(profile).orElseThrow().id());
		introduce(id, "Fourth name", "x");
		send(delete("/api/providers/" + id + "/requested-change"), "").andExpect(status().isNoContent());
		assertThat(providers.findRequestedChange(profile)).isEmpty();
		page(slug).andExpect(jsonPath("$.name").value("New name"));
	}

	@Test
	void aRejectedRegistrationCannotChange() throws Exception {
		var id = filled("BUSINESS");
		providers.submit(ProfileRef.provider(id));
		providers.reject(ProfileRef.provider(id));
		send(put("/api/providers/" + id + "/hours"), HOURS).andExpect(jsonPath("$.code").value("rejected"));
		introduce(id, name, "x").andExpect(jsonPath("$.code").value("rejected"));
		refused("status_conflict", () -> providers.submit(ProfileRef.provider(id)));
	}

	@Test
	void aProviderIsHiddenUntilEveryHoldIsLifted() throws Exception {
		var id = filled("BUSINESS");
		send(post("/api/providers/" + id + "/pause"), "").andExpect(jsonPath("$.code").value("not_approved"));
		approve(ProfileRef.provider(id));
		send(post("/api/providers/" + id + "/pause"), "").andExpect(status().isNoContent());
		send(post("/api/providers/" + id + "/pause"), "").andExpect(status().isNoContent());
		page(slug).andExpect(status().isNotFound());
		staff(post("/api/admin/providers/" + id + "/suspend"), "{}").andExpect(status().isBadRequest());
		staff(post("/api/admin/providers/" + id + "/suspend"), "{\"reason\":\"Fake photos\"}").andExpect(status().isNoContent());
		send(post("/api/providers/" + id + "/resume"), "").andExpect(status().isNoContent());
		page(slug).andExpect(status().isNotFound());
		send(get("/api/providers/mine"), "").andExpect(jsonPath("$.providers[0].details.status").value("HIDDEN"))
				.andExpect(jsonPath("$.providers[0].holds.length()").value(1))
				.andExpect(jsonPath("$.providers[0].holds[0].reason").value("Fake photos"));
		staff(post("/api/admin/providers/" + id + "/restore"), "").andExpect(status().isNoContent());
		page(slug).andExpect(status().isOk());
		assertThat(events.stream(ProviderHidden.class)).containsExactly(new ProviderHidden(id));
		assertThat(events.stream(ProviderListed.class)).hasSize(2);
		assertThat(jdbc.sql("select action from audit.entry where target_id = ? and action like 'provider.hold%'")
				.param(id.toString()).query(String.class).list()).hasSize(4);
	}

	@Test
	void onlyManagersAndStaffSeeAndChangeAProvider() throws Exception {
		var id = filled("BUSINESS");
		var owner = user;
		user = addUser("Stranger");
		introduce(id, name, "Mine now").andExpect(status().isNotFound());
		send(get("/api/providers/" + id + "/preview"), "").andExpect(status().isNotFound());
		send(put("/api/providers/" + id + "/contacts"), CONTACTS).andExpect(status().isNotFound());
		send(post("/api/providers/" + id + "/pause"), "").andExpect(status().isNotFound());
		send(delete("/api/providers/" + id + "/requested-change"), "").andExpect(status().isNotFound());
		saveCompany(UUID.randomUUID(), "x", "y").andExpect(status().isNotFound());
		send(get("/api/admin/providers"), "").andExpect(status().isForbidden());
		mvc.perform(get("/api/providers/mine")).andExpect(status().isUnauthorized());
		assertThat(providers.canManage(owner, ProfileRef.provider(id))).isTrue();
		assertThat(providers.canManage(user, ProfileRef.provider(id))).isFalse();

		staff(get("/api/admin/providers").param("name", name.toUpperCase()).param("status", "DRAFT"), "")
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(id.toString()));
		staff(get("/api/admin/providers/" + id), "").andExpect(jsonPath("$.provider.contacts.length()").value(2));
		var reader = security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(), Set.of("providers.read")).value();
		mvc.perform(post("/api/admin/providers/" + id + "/restore").header("Authorization", "Bearer " + reader))
				.andExpect(status().isForbidden());
	}

	@Test
	void wrongContactsHoursAndPlacesAreRefused() throws Exception {
		var id = providerId(register("BUSINESS", name));
		for (var wrong : List.of("PHONE|12", "EMAIL|me@home", "FACEBOOK|https://evil.example/facebook.com", "FACEBOOK|javascript:alert(1)",
				"INSTAGRAM|https://instagram.com@evil.example/x", "X|https://notx.com/me", "TIKTOK|https://tiktok.com")) {
			var parts = wrong.split("\\|");
			send(put("/api/providers/" + id + "/contacts"),
					"{\"contacts\":[{\"channel\":\"%s\",\"value\":\"%s\"}]}".formatted(parts[0], parts[1]))
					.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("contact_invalid"));
		}
		send(put("/api/providers/" + id + "/contacts"), "{\"contacts\":[{\"channel\":\"SMS\",\"value\":\"1\"}]}").andExpect(status().isBadRequest());
		for (var wrong : List.of("{\"day\":\"MONDAY\",\"opensAt\":\"08:00\"}", "{\"day\":\"MONDAY\"}",
				"{\"day\":\"MONDAY\",\"opensAt\":\"08:00\",\"closesAt\":\"09:00\",\"byAppointment\":true}")) {
			send(put("/api/providers/" + id + "/hours"), "{\"days\":[" + wrong + "]}").andExpect(jsonPath("$.code").value("hours_invalid"));
		}
		var monday = "{\"day\":\"MONDAY\",\"byAppointment\":true}";
		send(put("/api/providers/" + id + "/hours"), "{\"days\":[" + monday + "," + monday + "]}").andExpect(jsonPath("$.code").value("day_twice"));
		locate(id, UUID.randomUUID(), "x", 1).andExpect(jsonPath("$.code").value("area_not_found"));
		send(put("/api/providers/" + id + "/location"),
				"{\"areaId\":\"%s\",\"travelRadiusKm\":1,\"pin\":{\"latitude\":51.5,\"longitude\":0.1}}".formatted(area))
				.andExpect(jsonPath("$.code").value("pin_outside_area"));
		register("BUSINESS", "!!!").andExpect(jsonPath("$.code").value("name_invalid"));
	}

	@Test
	void aPhoneNumberInTheTextIsFlaggedForStaff() throws Exception {
		var id = filled("BUSINESS");
		introduce(id, name, "Open since 2019, jobs from 1,500,000").andExpect(jsonPath("$.flagged").value(false));
		introduce(id, name, "Call me on 0700-123 456").andExpect(jsonPath("$.flagged").value(true));
		staff(get("/api/admin/providers").param("flagged", "true"), "").andExpect(jsonPath("$[*].id").value(hasItem(id.toString())));
		staff(post("/api/admin/providers/" + id + "/clear-flag"), "").andExpect(status().isNoContent());
		// The same text again, for example with another photo, is not flagged twice.
		introduce(id, name, "Call me on 0700-123 456").andExpect(jsonPath("$.flagged").value(false));
		staff(get("/api/admin/providers").param("flagged", "true"), "").andExpect(jsonPath("$[*].id").value(not(hasItem(id.toString()))));
	}

	@Test
	void aDraftCanBeThrownAwayAndStartedAgain() throws Exception {
		register("COMPANY", name).andExpect(status().isCreated());
		register("INDIVIDUAL", name).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("already_owner"));
		send(delete("/api/providers/mine"), "").andExpect(status().isNoContent());
		send(delete("/api/providers/mine"), "").andExpect(status().isNotFound());
		var id = filled("INDIVIDUAL");
		providers.submit(ProfileRef.provider(id));
		send(delete("/api/providers/mine"), "").andExpect(jsonPath("$.code").value("already_submitted"));
	}

	@Test
	void twoProvidersWithTheSameNameGetTheirOwnAddress() throws Exception {
		approve(ProfileRef.provider(filled("BUSINESS")));
		user = addUser("Second");
		approve(ProfileRef.provider(filled("BUSINESS")));
		page(slug).andExpect(status().isOk());
		page(slug + "-2").andExpect(status().isOk());
	}

	@Test
	void theLogoIsUploadedFirstAndThenSavedWithTheName() throws Exception {
		var first = upload();
		var answer = send(post("/api/providers"), "{\"kind\":\"BUSINESS\",\"name\":\"%s\",\"photoId\":\"%s\"}".formatted(name, first))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.providers[0].details.photoUrl").value("/api/public/media/" + first));
		var id = providerId(answer);
		var second = upload();
		savePhoto(id, second).andExpect(jsonPath("$.details.photoId").value(second.toString()));
		savePhoto(id, second).andExpect(status().isOk());
		assertThat(media.find(first)).isEmpty();
		savePhoto(id, UUID.randomUUID()).andExpect(jsonPath("$.code").value("media_not_found"));
		assertThat(media.find(second)).isPresent();
	}

	@Test
	void nothingPersonalIsLeftWhenTheOwnerIsGone() throws Exception {
		var id = filled("BUSINESS");
		approve(ProfileRef.provider(id));
		closeProfile.execute(ProfileRef.provider(id));
		closeProfile.execute(ProfileRef.provider(id));
		page(slug).andExpect(status().isNotFound());
		var closed = providers.findProvider(id).orElseThrow();
		assertThat(closed.status()).isEqualTo(ListingStatus.CLOSED);
		assertThat(closed.name()).isEqualTo("Closed");
		assertThat(closed.location()).isNull();
		assertThat(providers.findContacts(id)).isEmpty();
		assertThat(events.stream(ProviderHidden.class)).hasSize(1);
		assertThat(events.stream(ProviderClosed.class)).containsExactly(new ProviderClosed(id));
		assertThat(membership.findOwned(user)).isEmpty();
	}

	/** From the deleted account, through membership, to the provider. Saves its data and deletes it again. */
	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void deletingTheAccountClosesTheProvider() throws Exception {
		UUID id = null;
		try {
			id = providerId(register("BUSINESS", name));
			transaction.executeWithoutResult(status -> publisher.publishEvent(new UserDeleted(user)));
			for (int i = 0; i < 100 && providers.findProvider(id).orElseThrow().status() != ListingStatus.CLOSED; i++) {
				Thread.sleep(50);
			}
			assertThat(providers.findProvider(id).orElseThrow().status()).isEqualTo(ListingStatus.CLOSED);
		}
		finally {
			jdbc.sql("delete from provider.provider where id = ?").param(id).update();
			jdbc.sql("delete from membership.manager where user_id = ?").param(user).update();
			jdbc.sql("delete from identity.\"user\" where id = ?").param(user).update();
		}
	}

	private UUID addUser(String firstName) {
		return jdbc.sql("insert into identity.\"user\" (email, first_name, last_name, status, verified_at) values (?, ?, 'Okello', 'ACTIVE', now()) returning id")
				.params(UUID.randomUUID() + "@example.com", firstName).query(UUID.class).single();
	}

	private UUID filled(String kind) throws Exception {
		var id = providerId(register(kind, name).andExpect(status().isCreated()));
		fill(id);
		return id;
	}

	private void fill(UUID id) throws Exception {
		introduce(id, name, "Pipes and taps").andExpect(status().isOk());
		locate(id, area, "Plot 4", 10).andExpect(status().isOk());
		send(put("/api/providers/" + id + "/hours"), HOURS).andExpect(status().isOk());
		send(put("/api/providers/" + id + "/contacts"), CONTACTS).andExpect(status().isOk());
	}

	private void approve(ProfileRef profile) {
		providers.submit(profile);
		providers.approve(profile);
	}

	private ResultActions register(String kind, String name) throws Exception {
		return send(post("/api/providers"), "{\"kind\":\"%s\",\"name\":\"%s\"}".formatted(kind, name));
	}

	private ResultActions introduce(UUID id, String name, String about) throws Exception {
		return send(put("/api/providers/" + id + "/introduction"), "{\"name\":\"%s\",\"about\":\"%s\"}".formatted(name, about));
	}

	private ResultActions savePhoto(UUID id, UUID photo) throws Exception {
		return send(put("/api/providers/" + id + "/introduction"), "{\"name\":\"%s\",\"photoId\":\"%s\"}".formatted(name, photo));
	}

	private ResultActions saveCompany(UUID id, String brandName, String legalName) throws Exception {
		return send(put("/api/companies/" + id), "{\"brandName\":\"%s\",\"legalName\":\"%s\"}".formatted(brandName, legalName));
	}

	/** With a pin in the centre of the area. */
	private ResultActions locate(UUID id, UUID area, String address, int radius) throws Exception {
		var pin = jdbc.sql("select '{\"latitude\":' || centre_lat || ',\"longitude\":' || centre_lng || '}' from geo.area where id = ?")
				.param(area).query(String.class).optional().orElse("null");
		return send(put("/api/providers/" + id + "/location"),
				"{\"areaId\":\"%s\",\"address\":\"%s\",\"travelRadiusKm\":%d,\"pin\":%s}".formatted(area, address, radius, pin));
	}

	private ResultActions page(String slug) throws Exception {
		return mvc.perform(get("/api/public/providers/" + slug));
	}

	private ResultActions companyPage() throws Exception {
		return mvc.perform(get("/api/public/companies/" + slug));
	}

	private UUID upload() throws Exception {
		var output = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB), "jpg", output);
		var answer = send(post("/api/media/uploads"), "{\"files\":[{\"purpose\":\"PROFILE_PHOTO\",\"contentType\":\"image/jpeg\",\"sizeBytes\":%d}]}"
				.formatted(output.size())).andReturn().getResponse().getContentAsString();
		storage.files.put(JsonPath.read(answer, "$[0].uploadUrl"), output.toByteArray());
		return UUID.fromString(JsonPath.read(answer, "$[0].mediaId"));
	}

	private static UUID providerId(ResultActions answer) throws Exception {
		return UUID.fromString(JsonPath.read(answer.andReturn().getResponse().getContentAsString(), "$.providers[0].details.id"));
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
		return call(request, body, security.tokenForUser(user, UUID.randomUUID()).value());
	}

	private ResultActions staff(MockHttpServletRequestBuilder request, String body) throws Exception {
		return call(request, body, security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(),
				Set.of("providers.read", "providers.moderate")).value());
	}

	private ResultActions call(MockHttpServletRequestBuilder request, String body, String token) throws Exception {
		return mvc.perform(request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private static void refused(String code, Runnable action) {
		assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", code));
	}

}
