package com.lookerservice.offering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
import com.lookerservice.media.MediaApi;
import com.lookerservice.offering.internal.usecase.catalog.HideRetiredService;
import com.lookerservice.offering.internal.usecase.catalog.MoveToMergedService;
import com.lookerservice.offering.internal.usecase.service.DeleteAllServices;
import com.lookerservice.offering.models.OfferedServiceStatus;
import com.lookerservice.offering.models.PermitNeeded;
import com.lookerservice.offering.models.ServicesChanged;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.provider.models.ProviderClosed;

@IntegrationTest
@RecordApplicationEvents
class OfferingTests {

	private UUID user = UUID.randomUUID();
	private UUID provider;
	private UUID repair;
	private UUID drains;
	private UUID wiring;

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	SecurityApi security;

	@Autowired
	OfferingApi offering;

	@Autowired
	MediaApi media;

	@Autowired
	TestStorage.InMemory storage;

	@Autowired
	MoveToMergedService moveToMergedService;

	@Autowired
	HideRetiredService hideRetiredService;

	@Autowired
	DeleteAllServices deleteAllServices;

	@Autowired
	ApplicationEvents events;

	@Autowired
	ApplicationEventPublisher publisher;

	@Autowired
	TransactionTemplate transaction;

	@BeforeEach
	void prepare() {
		provider = addProvider("APPROVED");
		repair = addCatalogService(false);
		drains = addCatalogService(false);
		wiring = addCatalogService(true);
	}

	@Test
	void anOwnerPicksServicesAndFillsInTheDetails() throws Exception {
		add(repair, drains).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].price.type").value("ON_REQUEST")).andExpect(jsonPath("$[0].status").value("VISIBLE"));
		add(repair).andExpect(jsonPath("$.length()").value(2));
		assertThat(events.stream(ServicesChanged.class)).containsExactly(new ServicesChanged(provider));

		var id = offered(repair);
		var photo = upload();
		var second = upload();
		save(id, "\"description\":\" Taps and pipes \",\"price\":{\"type\":\"RANGE\",\"from\":20000,\"to\":80000,\"unit\":\"JOB\"}", photo, second)
				.andExpect(status().isOk()).andExpect(jsonPath("$.description").value("Taps and pipes"))
				.andExpect(jsonPath("$.portfolio[0].file.url").value("/api/public/media/" + photo))
				.andExpect(jsonPath("$.portfolio[1].file.id").value(second.toString()));
		// The other way round, without the first upload again, and one less.
		var third = upload();
		save(id, "\"description\":\"Taps\"", third, second).andExpect(jsonPath("$.portfolio[0].file.id").value(third.toString()))
				.andExpect(jsonPath("$.portfolio[1].file.id").value(second.toString())).andExpect(jsonPath("$.price.type").value("ON_REQUEST"));
		assertThat(media.find(photo)).isEmpty();
		assertThat(jdbc.sql("select count(*) from audit.entry where action = 'offering.price_changed' and target_id = ?")
				.param(id.toString()).query(Long.class).single()).isEqualTo(2);

		page().andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].portfolio.length()").value(2));
		save(id, "\"active\":false", third).andExpect(jsonPath("$.status").value("SWITCHED_OFF"));
		page().andExpect(jsonPath("$.length()").value(1));

		send(delete(services() + "/" + id), "").andExpect(status().isNoContent());
		send(delete(services() + "/" + id), "").andExpect(status().isNotFound());
		assertThat(media.find(third)).isEmpty();
		send(get(services()), "").andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void aRefusedPhotoLeavesTheServiceAsItWas() throws Exception {
		add(repair);
		var id = offered(repair);
		save(id, "\"description\":\"Before\"").andExpect(status().isOk());
		save(id, "\"description\":\"After\"", upload(), UUID.randomUUID()).andExpect(jsonPath("$.code").value("media_not_found"));
		var used = upload();
		save(id, "\"description\":\"Before\"", used).andExpect(status().isOk());
		add(drains);
		save(offered(drains), "\"description\":\"After\"", used).andExpect(jsonPath("$.code").value("media_in_use"));
		assertThat(offering.findService(id).orElseThrow().description()).isEqualTo("Before");
		assertThat(offering.findService(offered(drains)).orElseThrow().description()).isNull();
		save(id, "\"description\":\"x\"", used, used).andExpect(jsonPath("$.code").value("media_twice"));
	}

	@Test
	void wrongPricesAndServicesAreRefused() throws Exception {
		add(repair);
		var id = offered(repair);
		for (var price : List.of("{\"type\":\"FIXED\"}", "{\"type\":\"FIXED\",\"from\":0}", "{\"type\":\"FIXED\",\"from\":5,\"to\":6}",
				"{\"type\":\"RANGE\",\"from\":5,\"to\":5}", "{\"type\":\"RANGE\",\"from\":5}", "{\"type\":\"ON_REQUEST\",\"from\":5}",
				"{\"type\":\"STARTING_FROM\",\"from\":99999999999}")) {
			save(id, "\"price\":" + price).andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("price_invalid"));
		}
		save(id, "\"price\":{\"type\":\"STARTING_FROM\",\"from\":5000,\"unit\":\"HOUR\"}").andExpect(status().isOk())
				.andExpect(jsonPath("$.price.from").value(5000));
		add(UUID.randomUUID()).andExpect(jsonPath("$.code").value("service_not_found"));
		jdbc.sql("update catalog.service set active = false where id = ?").param(drains).update();
		add(drains).andExpect(jsonPath("$.code").value("service_not_found"));
		send(post(services()), "{\"serviceIds\":[]}").andExpect(status().isBadRequest());
	}

	@Test
	void aServiceThatNeedsAPermitWaitsForStaff() throws Exception {
		add(repair, wiring).andExpect(jsonPath("$[*].status").value(hasItem("WAITING_FOR_PERMIT")));
		var id = offered(wiring);
		assertThat(events.stream(PermitNeeded.class)).containsExactly(new PermitNeeded(provider, id));
		page().andExpect(jsonPath("$.length()").value(1));
		offering.refusePermit(id);
		assertThat(offering.findService(id).orElseThrow().status()).isEqualTo(OfferedServiceStatus.PERMIT_REFUSED);
		offering.approvePermit(id);
		page().andExpect(jsonPath("$.length()").value(2));

		// Staff look at a draft as a whole, so it does not ask for each service.
		provider = addProvider("DRAFT");
		add(wiring).andExpect(status().isOk());
		page().andExpect(status().isNotFound());
		assertThat(events.stream(PermitNeeded.class)).hasSize(1);
		provider = addProvider("REJECTED");
		add(repair).andExpect(jsonPath("$.code").value("rejected"));
	}

	@Test
	void onlyManagersChangeServices() throws Exception {
		add(repair);
		var id = offered(repair);
		var mine = user;
		user = UUID.randomUUID();
		add(drains).andExpect(status().isNotFound());
		send(get(services()), "").andExpect(status().isNotFound());
		save(id, "\"description\":\"x\"").andExpect(status().isNotFound());
		send(delete(services() + "/" + id), "").andExpect(status().isNotFound());
		send(post("/api/providers/" + provider + "/service-suggestions"), "{\"name\":\"x\"}").andExpect(status().isNotFound());
		mvc.perform(get(services())).andExpect(status().isUnauthorized());

		// Their own provider does not open the service of somebody else.
		var victim = provider;
		provider = addProvider("APPROVED");
		save(id, "\"description\":\"x\"").andExpect(jsonPath("$.code").value("offered_service_not_found"));
		send(delete(services() + "/" + id), "").andExpect(jsonPath("$.code").value("offered_service_not_found"));
		user = mine;
		provider = victim;
		send(post("/api/providers/" + provider + "/service-suggestions"), "{\"name\":\"Well digging\"}").andExpect(status().isNoContent());
		assertThat(jdbc.sql("select name from catalog.service_suggestion where provider_id = ?").param(provider)
				.query(String.class).list()).containsExactly("Well digging");
	}

	@Test
	void phoneNumbersInTextsAndCaptionsAreFlagged() throws Exception {
		add(repair);
		var id = offered(repair);
		var photo = upload();
		var body = "{\"portfolio\":[{\"mediaId\":\"" + photo + "\",\"kind\":\"PHOTO\",\"caption\":\"Call 0700 123 456\"}]}";
		send(put(services() + "/" + id), body).andExpect(status().isOk());
		staff(get("/api/admin/offering/flagged")).andExpect(jsonPath("$[*].id").value(hasItem(id.toString())));
		staff(post("/api/admin/offering/services/" + id + "/clear-flag")).andExpect(status().isNoContent());
		send(put(services() + "/" + id), body).andExpect(status().isOk());
		staff(get("/api/admin/offering/flagged")).andExpect(jsonPath("$[*].id").value(not(hasItem(id.toString()))));
		staff(get("/api/admin/offering/providers/" + provider + "/services")).andExpect(jsonPath("$.length()").value(1));
		send(get("/api/admin/offering/flagged"), "").andExpect(status().isForbidden());
	}

	@Test
	void mergedAndRetiredServicesAreFollowed() throws Exception {
		add(repair, drains);
		var first = offered(repair);
		var second = offered(drains);
		var photos = List.of(upload(), upload());
		save(first, "\"description\":\"Old\"", photos.get(0));
		save(second, "\"description\":\"Stays\"", photos.get(1));
		mergeInCatalog(repair, drains);
		moveToMergedService.execute(repair, drains);
		moveToMergedService.execute(repair, drains);
		var left = offering.findServices(provider);
		assertThat(left).hasSize(1);
		assertThat(left.getFirst().description()).isEqualTo("Stays");
		assertThat(left.getFirst().portfolio()).extracting(item -> item.file().id()).containsExactly(photos.get(1), photos.get(0));

		// Merged once more before the first merge was heard of, into one that needs a permit.
		var last = addCatalogService(false);
		mergeInCatalog(drains, last);
		mergeInCatalog(last, wiring);
		jdbc.sql("update catalog.service set merged_into_id = ? where id = ?").params(wiring, drains).update();
		moveToMergedService.execute(drains, last);
		assertThat(offering.findService(second).orElseThrow().serviceId()).isEqualTo(wiring);
		assertThat(events.stream(PermitNeeded.class)).containsExactly(new PermitNeeded(provider, second));

		jdbc.sql("update catalog.service set active = false where id = ?").param(wiring).update();
		var before = events.stream(ServicesChanged.class).count();
		hideRetiredService.execute(wiring);
		assertThat(events.stream(ServicesChanged.class)).hasSize((int) before + 1);
		page().andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void nothingIsLeftOfAProviderThatIsGone() throws Exception {
		add(repair);
		var photo = upload();
		save(offered(repair), "\"description\":\"x\"", photo).andExpect(status().isOk());
		deleteAllServices.execute(provider);
		deleteAllServices.execute(provider);
		assertThat(offering.findServices(provider)).isEmpty();
		assertThat(media.find(photo)).isEmpty();
	}

	/** Through real event delivery. Saves its data and deletes it again. */
	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void aClosedProviderReachesOffering() throws Exception {
		try {
			jdbc.sql("insert into offering.provider_service (provider_id, service_id) values (?, ?)").params(provider, repair).update();
			transaction.executeWithoutResult(status -> publisher.publishEvent(new ProviderClosed(provider)));
			for (int i = 0; i < 100 && !offering.findServices(provider).isEmpty(); i++) {
				Thread.sleep(50);
			}
			assertThat(offering.findServices(provider)).isEmpty();
		}
		finally {
			jdbc.sql("delete from offering.provider_service where provider_id = ?").param(provider).update();
			jdbc.sql("delete from membership.manager where user_id = ?").param(user).update();
			jdbc.sql("delete from provider.provider where id = ?").param(provider).update();
			jdbc.sql("delete from catalog.service where id in (?, ?, ?)").params(repair, drains, wiring).update();
		}
	}

	private UUID addProvider(String status) {
		jdbc.sql("delete from membership.manager where user_id = ?").param(user).update();
		var id = jdbc.sql("insert into provider.provider (kind, name, status) values ('BUSINESS', 'Kato', ?) returning id")
				.param(status).query(UUID.class).single();
		jdbc.sql("insert into membership.manager (user_id, profile_type, profile_id, role) values (?, 'PROVIDER', ?, 'OWNER')")
				.params(user, id).update();
		return id;
	}

	private UUID addCatalogService(boolean permitRequired) {
		var name = "test-" + UUID.randomUUID();
		return jdbc.sql("insert into catalog.service (group_id, name, slug, permit_required) select id, ?, ?, ? from catalog.service_group limit 1 returning id")
				.params(name, name, permitRequired).query(UUID.class).single();
	}

	private void mergeInCatalog(UUID from, UUID into) {
		jdbc.sql("update catalog.service set active = false, merged_into_id = ? where id = ?").params(into, from).update();
	}

	private String services() {
		return "/api/providers/" + provider + "/services";
	}

	private ResultActions add(UUID... serviceIds) throws Exception {
		return send(post(services()), Stream.of(serviceIds).map(id -> "\"" + id + "\"").collect(Collectors.joining(",", "{\"serviceIds\":[", "]}")));
	}

	private UUID offered(UUID serviceId) {
		return offering.findServices(provider).stream().filter(service -> service.serviceId().equals(serviceId)).findFirst().orElseThrow().id();
	}

	private ResultActions save(UUID id, String fields, UUID... photos) throws Exception {
		var portfolio = Stream.of(photos).map(photo -> "{\"mediaId\":\"" + photo + "\",\"kind\":\"PHOTO\"}").collect(Collectors.joining(","));
		return send(put(services() + "/" + id), "{" + fields + ",\"portfolio\":[" + portfolio + "]}");
	}

	private ResultActions page() throws Exception {
		return mvc.perform(get("/api/public/providers/" + provider + "/services"));
	}

	private UUID upload() throws Exception {
		var output = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB), "jpg", output);
		var answer = send(post("/api/media/uploads"), "{\"files\":[{\"purpose\":\"SERVICE_PHOTO\",\"contentType\":\"image/jpeg\",\"sizeBytes\":%d}]}"
				.formatted(output.size())).andReturn().getResponse().getContentAsString();
		storage.files.put(JsonPath.read(answer, "$[0].uploadUrl"), output.toByteArray());
		return UUID.fromString(JsonPath.read(answer, "$[0].mediaId"));
	}

	private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
		return mvc.perform(request.header("Authorization", "Bearer " + security.tokenForUser(user, UUID.randomUUID()).value())
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions staff(MockHttpServletRequestBuilder request) throws Exception {
		return mvc.perform(request.header("Authorization", "Bearer " + security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(),
				Set.of("providers.read", "providers.moderate")).value()));
	}

}
