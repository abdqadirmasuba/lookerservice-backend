package com.lookerservice.media.internal.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.media.internal.domain.UploadedFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.platform.errors.ApiException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/** Checks what we send to R2, with a small web server in its place. */
class R2FileStorageTests {

	private static final UploadedFile UPLOAD = new UploadedFile("photo/1", 5, "\"v1\"");

	private final List<Request> requests = new CopyOnWriteArrayList<>();
	private int status = 200;
	private String answer = "";
	private HttpServer server;
	private R2FileStorage storage;

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/", this::handle);
		server.start();
		storage = new R2FileStorage(URI.create("http://127.0.0.1:" + server.getAddress().getPort()), "key", "secret",
				"bucket");
	}

	@AfterEach
	void stop() {
		storage.destroy();
		server.stop(0);
	}

	@Test
	void anUploadLinkAcceptsOnlyTheAnnouncedTypeAndSize() {
		var link = storage.createUploadLink("photo/1", FileFacts.of(FileType.JPEG, 1234));
		assertThat(link.url()).contains("/bucket/uploads/photo/1?").contains("X-Amz-Expires=900")
				.contains("X-Amz-SignedHeaders=content-length%3Bcontent-type%3Bhost").doesNotContain("checksum");
		assertThat(link.headers()).containsOnlyKeys("Content-Type").containsEntry("Content-Type", "image/jpeg");
		assertThat(requests).isEmpty();
	}

	@Test
	void aLinkExpires() {
		var link = storage.createLink("document/1", Duration.ofMinutes(5));
		assertThat(link.url()).contains("/bucket/document/1?").contains("X-Amz-Expires=300");
		assertThat(link.expiresAt()).isBefore(Instant.now().plus(Duration.ofMinutes(6)));
	}

	@Test
	void readsAnUploadOnlyWhileItIsTheSame() {
		answer = "hello";
		var found = storage.findUpload("photo/1").orElseThrow();
		assertThat(found.version()).isEqualTo("\"v1\"");
		assertThat(storage.readUpload(UPLOAD, 2, 5)).isEqualTo("hello".getBytes(StandardCharsets.US_ASCII));
		var read = requests.getLast();
		assertThat(read.line()).isEqualTo("GET /bucket/uploads/photo/1");
		assertThat(read.header("Range")).isEqualTo("bytes=2-6");
		assertThat(read.header("If-Match")).isEqualTo("\"v1\"");

		status = 412;
		assertThatThrownBy(() -> storage.readUpload(UPLOAD, 0, 5)).isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", "upload_changed"));
	}

	@Test
	void keepsExactlyTheCheckedUpload() {
		answer = "<CopyObjectResult><ETag>\"v2\"</ETag></CopyObjectResult>";
		storage.keepUpload(UPLOAD, FileType.MP4, Visibility.PUBLIC);
		var copy = requests.getLast();
		assertThat(copy.line()).isEqualTo("PUT /bucket/photo/1");
		assertThat(copy.header("x-amz-copy-source")).isEqualTo("bucket/uploads/photo/1");
		assertThat(copy.header("x-amz-copy-source-if-match")).isEqualTo("\"v1\"");
		assertThat(copy.header("x-amz-metadata-directive")).isEqualTo("REPLACE");
		assertThat(copy.header("Content-Type")).isEqualTo("video/mp4");

		storage.keepUpload(UPLOAD, FileType.PDF, Visibility.PRIVATE);
		assertThat(requests.getLast().line()).isEqualTo("PUT /bucket/photo/1");
		assertThat(requests.getLast().header("Cache-Control")).isEqualTo("private, no-store");
	}

	/** R2 refuses Amazon's chunked uploads. */
	@Test
	void savesAFileInOnePiece() {
		storage.save("photo/1", "small".getBytes(StandardCharsets.US_ASCII), FileType.JPEG, Visibility.PUBLIC);
		var save = requests.getLast();
		assertThat(save.line()).isEqualTo("PUT /bucket/photo/1");
		assertThat(save.body()).isEqualTo("small");
		assertThat(save.header("Cache-Control")).contains("immutable");
		assertThat(save.header("x-amz-content-sha256")).doesNotContain("STREAMING");
	}

	@Test
	void deletesInTheRightPlace() {
		status = 204;
		storage.deleteUpload("photo/1");
		storage.delete("photo/1");
		assertThat(requests).extracting(Request::line).containsExactly("DELETE /bucket/uploads/photo/1",
				"DELETE /bucket/photo/1");
	}

	@Test
	void aMissingUploadIsNotAnErrorButAWrongKeyIs() {
		status = 404;
		assertThat(storage.findUpload("photo/1")).isEmpty();
		status = 403;
		assertThatThrownBy(() -> storage.findUpload("photo/1")).isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", "media_unavailable"));
	}

	private void handle(HttpExchange exchange) throws IOException {
		var body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
		requests.add(new Request(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath(), exchange, body));
		exchange.getResponseHeaders().set("ETag", "\"v1\"");
		var bytes = answer.getBytes(StandardCharsets.UTF_8);
		var empty = status == 204 || bytes.length == 0 || exchange.getRequestMethod().equals("HEAD");
		if (exchange.getRequestMethod().equals("HEAD")) {
			exchange.getResponseHeaders().set("Content-Length", String.valueOf(bytes.length));
		}
		exchange.sendResponseHeaders(status, empty ? -1 : bytes.length);
		if (!empty) {
			exchange.getResponseBody().write(bytes);
		}
		exchange.close();
	}

	private record Request(String line, HttpExchange exchange, String body) {

		String header(String name) {
			return exchange.getRequestHeaders().getFirst(name);
		}

	}

}
