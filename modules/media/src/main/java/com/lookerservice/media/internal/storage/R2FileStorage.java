package com.lookerservice.media.internal.storage;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.http.HttpStatus;

import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.media.internal.domain.UploadLink;
import com.lookerservice.media.internal.domain.UploadedFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.models.PrivateLink;
import com.lookerservice.platform.errors.ApiException;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.MetadataDirective;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/** Cloudflare R2, through its S3 interface. */
public class R2FileStorage implements FileStorage, DisposableBean {

	private static final Logger log = LoggerFactory.getLogger(R2FileStorage.class);

	private static final Duration UPLOAD_LINK_LIFETIME = Duration.ofMinutes(15);
	/** Delete what is left here after a day with a lifecycle rule in Cloudflare; see README.md. */
	private static final String UPLOADS = "uploads/";

	private final S3Client client;
	private final S3Presigner presigner;
	private final String bucket;

	public R2FileStorage(URI endpoint, String accessKeyId, String secretAccessKey, String bucket) {
		var login = StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey));
		// R2 refuses Amazon's chunked uploads, and does not know all of its extra checksums.
		var settings = S3Configuration.builder().pathStyleAccessEnabled(true).chunkedEncodingEnabled(false).build();
		this.client = S3Client.builder().endpointOverride(endpoint).region(Region.of("auto")).credentialsProvider(login)
				.serviceConfiguration(settings)
				.requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
				.responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
				.httpClientBuilder(UrlConnectionHttpClient.builder().connectionTimeout(Duration.ofSeconds(10))
						.socketTimeout(Duration.ofSeconds(30)))
				.build();
		this.presigner = S3Presigner.builder().endpointOverride(endpoint).region(Region.of("auto"))
				.credentialsProvider(login).serviceConfiguration(settings).build();
		this.bucket = bucket;
	}

	@Override
	public boolean isAvailable() {
		return true;
	}

	/** The type and size are part of the signature, so R2 refuses any other file. */
	@Override
	public UploadLink createUploadLink(String key, FileFacts expected) {
		var signed = presigner.presignPutObject(link -> link.signatureDuration(UPLOAD_LINK_LIFETIME)
				.putObjectRequest(put -> put.bucket(bucket).key(UPLOADS + key)
						.contentType(expected.type().contentType()).contentLength(expected.sizeBytes())));
		return new UploadLink(signed.url().toString(), Map.of("Content-Type", expected.type().contentType()),
				signed.expiration());
	}

	@Override
	public Optional<UploadedFile> findUpload(String key) {
		return call(() -> {
			try {
				var found = client.headObject(head -> head.bucket(bucket).key(UPLOADS + key));
				return Optional.of(new UploadedFile(key, found.contentLength(), found.eTag()));
			}
			catch (S3Exception ex) {
				if (ex.statusCode() == 404) {
					return Optional.empty();
				}
				throw ex;
			}
		});
	}

	@Override
	public byte[] readUpload(UploadedFile upload, long from, int length) {
		return call(() -> client.getObjectAsBytes(get -> get.bucket(bucket).key(UPLOADS + upload.storageKey())
				.ifMatch(upload.version()).range("bytes=" + from + "-" + (from + length - 1))).asByteArray());
	}

	@Override
	public void keepUpload(UploadedFile upload, FileType type, Visibility visibility) {
		call(() -> client.copyObject(copy -> copy.sourceBucket(bucket).sourceKey(UPLOADS + upload.storageKey())
				.copySourceIfMatch(upload.version()).destinationBucket(bucket)
				.destinationKey(upload.storageKey()).metadataDirective(MetadataDirective.REPLACE)
				.contentType(type.contentType()).cacheControl(cacheControl(visibility))));
	}

	@Override
	public void save(String key, byte[] content, FileType type, Visibility visibility) {
		call(() -> client.putObject(put -> put.bucket(bucket).key(key).contentType(type.contentType())
				.cacheControl(cacheControl(visibility)), RequestBody.fromBytes(content)));
	}

	@Override
	public void deleteUpload(String key) {
		call(() -> client.deleteObject(delete -> delete.bucket(bucket).key(UPLOADS + key)));
	}

	@Override
	public void delete(String key) {
		call(() -> client.deleteObject(delete -> delete.bucket(bucket).key(key)));
	}

	@Override
	public PrivateLink createLink(String key, Duration lifetime) {
		var signed = presigner.presignGetObject(link -> link.signatureDuration(lifetime)
				.getObjectRequest(get -> get.bucket(bucket).key(key)));
		return new PrivateLink(signed.url().toString(), signed.expiration());
	}

	@Override
	public void destroy() {
		client.close();
		presigner.close();
	}

	/** A public file never changes: a new photo gets a new address. */
	private static String cacheControl(Visibility visibility) {
		return visibility == Visibility.PUBLIC ? "public, max-age=31536000, immutable" : "private, no-store";
	}

	private static <T> T call(Supplier<T> request) {
		try {
			return request.get();
		}
		catch (SdkException ex) {
			if (ex instanceof S3Exception answer && (answer.statusCode() == 412 || answer.statusCode() == 404)) {
				throw ApiException.conflict("upload_changed", "The file changed while we checked it. Please upload it again.");
			}
			log.error("Cloudflare R2 did not do what we asked", ex);
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "media_unavailable",
					"We cannot reach the file storage. Please try again in a few minutes.");
		}
	}

}
