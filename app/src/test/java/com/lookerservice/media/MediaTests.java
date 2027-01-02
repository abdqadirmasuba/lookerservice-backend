package com.lookerservice.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.lookerservice.IntegrationTest;
import com.lookerservice.TestStorage;
import com.lookerservice.media.internal.usecase.cleanup.DeleteUnusedFiles;
import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;

@IntegrationTest
class MediaTests {

	private static final byte[] PDF = "%PDF-1.7 a national ID".getBytes(StandardCharsets.US_ASCII);

	private final UUID user = UUID.randomUUID();
	private final MediaOwner owner = new MediaOwner("provider", UUID.randomUUID());

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	MediaApi media;

	@Autowired
	SecurityApi security;

	@Autowired
	TestStorage.InMemory storage;

	@Autowired
	DeleteUnusedFiles deleteUnusedFiles;

	@BeforeEach
	void emptyTheStorage() {
		storage.files.clear();
	}

	@Test
	void thePhotosOfAServiceAreUploadedAndSavedTogether() throws Exception {
		var photo = photo();
		var answer = request(file("SERVICE_PHOTO", "image/jpeg", photo.length), file("SERVICE_PHOTO", "image/jpeg", photo.length),
				file("SERVICE_VIDEO", "video/mp4", video(60).length)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.length()").value(3)).andExpect(jsonPath("$[2].headers.Content-Type").value("video/mp4"))
				.andReturn().getResponse().getContentAsString();
		List<String> urls = JsonPath.read(answer, "$[*].uploadUrl");
		var ids = JsonPath.<List<String>>read(answer, "$[*].mediaId").stream().map(UUID::fromString).toList();
		var photos = ids.subList(0, 2);

		storage.files.put(urls.get(0), photo);
		storage.files.put(urls.get(2), video(60));
		// The second photo did not arrive. The first is kept, so only the second has to be sent again.
		assertThatThrownBy(() -> media.receive(photos, user, MediaPurpose.SERVICE_PHOTO)).isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", "upload_missing").containsEntry("mediaId", ids.get(1)));
		storage.files.put(urls.get(1), photo);
		media.receive(photos, user, MediaPurpose.SERVICE_PHOTO);
		media.receive(ids.subList(2, 3), user, MediaPurpose.SERVICE_VIDEO);
		media.attach(photos, user, MediaPurpose.SERVICE_PHOTO, owner);

		var month = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyy/MM/"));
		assertThat(storage.files).containsOnlyKeys("images/services/" + month + ids.get(0), "images/services/" + month + ids.get(1),
				"videos/services/" + month + ids.get(2));
		var first = media.find(ids.get(0)).orElseThrow();
		assertThat(first.width()).isEqualTo(1600);
		assertThat(first.height()).isEqualTo(800);
		assertThat(first.sizeBytes()).isEqualTo(storage.files.get("images/services/" + month + ids.get(0)).length);
		assertThat(media.findAll(ids)).hasSize(3);
		assertThat(media.find(ids.get(2)).orElseThrow().durationSeconds()).isEqualTo(60);
	}

	@Test
	void everyoneCanOpenAPhotoAtItsLastingAddress() throws Exception {
		var id = upload("PROFILE_PHOTO", "image/jpeg", photo());
		mvc.perform(get("/api/public/media/" + id)).andExpect(status().isNotFound());
		media.receive(List.of(id), user, MediaPurpose.PROFILE_PHOTO);
		mvc.perform(get(media.find(id).orElseThrow().url())).andExpect(status().isFound())
				.andExpect(header().string("Location", allOf(startsWith("https://storage.example/images/profiles/"), endsWith("?for=PT6H"))))
				.andExpect(header().string("Cache-Control", "max-age=18000, public"));
		media.remove(id);
		mvc.perform(get("/api/public/media/" + id)).andExpect(status().isNotFound());
	}

	@Test
	void aDocumentIsNeverPublicAndEveryOpeningIsRecorded() throws Exception {
		var id = readyDocument();
		assertThat(media.find(id).orElseThrow().url()).isNull();
		mvc.perform(get("/api/public/media/" + id)).andExpect(status().isNotFound());
		assertThat(media.openDocument(id).url()).startsWith("https://storage.example/documents/vetting/").endsWith("?for=PT5M");
		assertThat(jdbc.sql("select count(*) from audit.entry where action = 'media.document_opened' and target_id = ?")
				.param(id.toString()).query(Long.class).single()).isEqualTo(1);

		var photo = upload("SERVICE_PHOTO", "image/jpeg", photo());
		media.receive(List.of(photo), user, MediaPurpose.SERVICE_PHOTO);
		refused("media_not_found", () -> media.openDocument(photo));
	}

	@Test
	void refusesFilesThatAreTooLargeOrSomethingElse() throws Exception {
		request(file("SERVICE_PHOTO", "application/pdf", 100)).andExpect(jsonPath("$.code").value("file_type_not_allowed"));
		request(file("VETTING_DOCUMENT", "text/html", 100)).andExpect(jsonPath("$.code").value("file_type_not_allowed"));
		request(file("SERVICE_PHOTO", "image/png", 11 * 1024 * 1024)).andExpect(jsonPath("$.code").value("file_too_large"));
		request(file("SERVICE_PHOTO", "image/png", 0)).andExpect(status().isBadRequest());
		request(file("SOMETHING", "image/png", 100)).andExpect(status().isBadRequest());
		request().andExpect(status().isBadRequest());
		request(Collections.nCopies(11, file("SERVICE_PHOTO", "image/png", 100)).toArray(String[]::new)).andExpect(status().isBadRequest());
		// One wrong file: none is started.
		request(file("SERVICE_PHOTO", "image/png", 100), file("SERVICE_PHOTO", "text/html", 100)).andExpect(status().isUnprocessableContent());
		assertThat(jdbc.sql("select count(*) from media.media_file where uploaded_by = ?").param(user).query(Long.class).single()).isZero();

		var page = upload("SERVICE_PHOTO", "image/png", "<script>alert(1)</script>".getBytes(StandardCharsets.US_ASCII));
		refused("file_not_as_announced", () -> media.receive(List.of(page), user, MediaPurpose.SERVICE_PHOTO));
		var longVideo = upload("SERVICE_VIDEO", "video/mp4", video(61));
		refused("video_too_long", () -> media.receive(List.of(longVideo), user, MediaPurpose.SERVICE_VIDEO));
		assertThat(storage.files.keySet()).allMatch(name -> name.startsWith("uploads/"));
	}

	@Test
	void onlyTheUploaderCanUseAFileAndOnlyOnce() throws Exception {
		mvc.perform(post("/api/media/uploads").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized());
		var id = upload("VETTING_DOCUMENT", "application/pdf", PDF);
		var ids = List.of(id);
		refused("media_not_found", () -> media.attach(ids, user, MediaPurpose.VETTING_DOCUMENT, owner));
		refused("media_not_found", () -> media.receive(ids, UUID.randomUUID(), MediaPurpose.VETTING_DOCUMENT));
		refused("media_not_found", () -> media.receive(ids, user, MediaPurpose.SERVICE_PHOTO));
		media.receive(ids, user, MediaPurpose.VETTING_DOCUMENT);
		media.receive(ids, user, MediaPurpose.VETTING_DOCUMENT);

		refused("media_not_found", () -> media.attach(ids, UUID.randomUUID(), MediaPurpose.VETTING_DOCUMENT, owner));
		refused("media_not_found", () -> media.attach(ids, user, MediaPurpose.SERVICE_PHOTO, owner));
		media.attach(ids, user, MediaPurpose.VETTING_DOCUMENT, owner);
		media.attach(ids, user, MediaPurpose.VETTING_DOCUMENT, owner);
		refused("media_in_use", () -> media.attach(ids, user, MediaPurpose.VETTING_DOCUMENT, new MediaOwner("provider", UUID.randomUUID())));
	}

	@Test
	void removedAndUnusedFilesAreDeleted() throws Exception {
		var used = readyDocument();
		var removed = readyDocument();
		var unused = readyDocument();
		var fresh = readyDocument();
		var abandoned = upload("VETTING_DOCUMENT", "application/pdf", PDF);
		media.attach(List.of(used, removed), user, MediaPurpose.VETTING_DOCUMENT, owner);
		jdbc.sql("update media.media_file set created_at = now() - interval '25 hours' where id in (:old)")
				.param("old", List.of(used, unused, abandoned)).update();

		media.remove(removed);
		assertThat(media.find(removed)).isEmpty();
		assertThat(storage.files).hasSize(5);

		deleteUnusedFiles.execute();
		assertThat(storage.files.keySet()).hasSize(2).allMatch(name -> name.endsWith(used.toString()) || name.endsWith(fresh.toString()));
		assertThat(jdbc.sql("select id from media.media_file where uploaded_by = ?").param(user).query(UUID.class).list())
				.containsExactlyInAnyOrder(used, fresh);
	}

	private UUID readyDocument() throws Exception {
		var id = upload("VETTING_DOCUMENT", "application/pdf", PDF);
		media.receive(List.of(id), user, MediaPurpose.VETTING_DOCUMENT);
		return id;
	}

	/** Asks for a link and sends the file there, as the website does. */
	private UUID upload(String purpose, String contentType, byte[] file) throws Exception {
		var answer = request(file(purpose, contentType, file.length)).andExpect(status().isCreated()).andReturn().getResponse()
				.getContentAsString();
		storage.files.put(JsonPath.read(answer, "$[0].uploadUrl"), file);
		return UUID.fromString(JsonPath.read(answer, "$[0].mediaId"));
	}

	private static String file(String purpose, String contentType, long size) {
		return "{\"purpose\":\"%s\",\"contentType\":\"%s\",\"sizeBytes\":%d}".formatted(purpose, contentType, size);
	}

	private ResultActions request(String... files) throws Exception {
		return mvc.perform(post("/api/media/uploads").contentType(MediaType.APPLICATION_JSON)
				.header("Authorization", "Bearer " + security.tokenForUser(user, UUID.randomUUID()).value())
				.content("{\"files\":[" + String.join(",", files) + "]}"));
	}

	private static void refused(String code, Runnable action) {
		assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", code));
	}

	private static byte[] photo() throws Exception {
		var output = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(2000, 1000, BufferedImage.TYPE_INT_RGB), "jpg", output);
		return output.toByteArray();
	}

	/** The smallest file that says it is a video of this length. */
	private static byte[] video(int seconds) {
		return ByteBuffer.allocate(132)
				.putInt(16).put("ftypisom".getBytes(StandardCharsets.US_ASCII)).putInt(0)
				.putInt(116).put("moov".getBytes(StandardCharsets.US_ASCII))
				.putInt(108).put("mvhd".getBytes(StandardCharsets.US_ASCII))
				.putInt(32 + 12, 1000).putInt(32 + 16, seconds * 1000).array();
	}

}
