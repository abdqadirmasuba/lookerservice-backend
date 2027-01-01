package com.lookerservice.identity.internal.usecase.code;

import java.security.SecureRandom;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.IdentityMessages;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.SentCode;
import com.lookerservice.identity.internal.persistence.OtpChallengeRepository;

@Component
public class SendCode {

	private static final SecureRandom RANDOM = new SecureRandom();

	private final OtpChallengeRepository challenges;
	private final PasswordEncoder encoder;
	private final SendMessage sendMessage;

	public SendCode(OtpChallengeRepository challenges, PasswordEncoder encoder, SendMessage sendMessage) {
		this.challenges = challenges;
		this.encoder = encoder;
		this.sendMessage = sendMessage;
	}

	/** @param userId null at sign-up */
	@Transactional
	public SentCode execute(OtpPurpose purpose, Contact contact, UUID userId) {
		var code = "%06d".formatted(RANDOM.nextInt(1_000_000));
		var sent = challenges.add(purpose, contact, userId, encoder.encode(code));
		sendMessage.execute(contact, IdentityMessages.CODE, Map.of("code", code));
		return sent;
	}

}
