package com.lookerservice.staff.internal.domain;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The secret shared with an authenticator app, such as Google Authenticator. Both sides make the same
 * 6 digits from it every 30 seconds (RFC 6238).
 *
 * @param value in base32, the form that these apps read
 */
public record SecondFactorSecret(String value) {

	private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
	private static final int STEP_SECONDS = 30;
	private static final int LENGTH = 32;

	public static SecondFactorSecret create() {
		var random = new SecureRandom();
		var value = new StringBuilder();
		for (int i = 0; i < LENGTH; i++) {
			value.append(BASE32.charAt(random.nextInt(BASE32.length())));
		}
		return new SecondFactorSecret(value.toString());
	}

	/** The time step this code belongs to. Accepts one step early or late, for a phone whose clock is a bit off. */
	public Optional<Long> findStep(String code, Instant now) {
		var current = stepAt(now);
		return Stream.of(current, current - 1, current + 1).filter(step -> codeAt(step).equals(code)).findFirst();
	}

	public static long stepAt(Instant time) {
		return time.getEpochSecond() / STEP_SECONDS;
	}

	public String codeAt(long step) {
		try {
			var mac = Mac.getInstance("HmacSHA1");
			mac.init(new SecretKeySpec(bytes(), "HmacSHA1"));
			var hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());
			int offset = hash[hash.length - 1] & 0xf;
			int number = ByteBuffer.wrap(hash, offset, Integer.BYTES).getInt() & 0x7fffffff;
			return "%06d".formatted(number % 1_000_000);
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException(ex);
		}
	}

	/** What the QR code on the setup page holds. */
	public String uri(String email) {
		return "otpauth://totp/LookerService:" + URLEncoder.encode(email, StandardCharsets.UTF_8) + "?secret=" + value
				+ "&issuer=LookerService";
	}

	private byte[] bytes() {
		var bytes = new ByteArrayOutputStream();
		int buffer = 0;
		int bits = 0;
		for (char letter : value.toCharArray()) {
			buffer = (buffer << 5 | BASE32.indexOf(letter)) & 0xfff;
			bits += 5;
			if (bits >= 8) {
				bits -= 8;
				bytes.write(buffer >> bits);
			}
		}
		return bytes.toByteArray();
	}

	/** Keeps the secret out of logs. */
	@Override
	public String toString() {
		return "SecondFactorSecret";
	}

}
