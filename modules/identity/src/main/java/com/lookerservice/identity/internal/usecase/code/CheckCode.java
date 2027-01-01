package com.lookerservice.identity.internal.usecase.code;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.domain.OtpChallenge;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.persistence.OtpChallengeRepository;
import com.lookerservice.platform.errors.ApiException;

@Component
public class CheckCode {

	private final OtpChallengeRepository challenges;
	private final PasswordEncoder encoder;

	public CheckCode(OtpChallengeRepository challenges, PasswordEncoder encoder) {
		this.challenges = challenges;
		this.encoder = encoder;
	}

	/** Answers the same for every kind of wrong, so it gives nothing away. A wrong guess stays counted. */
	@Transactional(noRollbackFor = ApiException.class)
	public OtpChallenge execute(UUID challengeId, OtpPurpose purpose, String code) {
		var challenge = challenges.lock(challengeId, purpose)
				.filter(found -> found.isOpen(OffsetDateTime.now()))
				.orElseThrow(CheckCode::wrongCode);
		if (!encoder.matches(code, challenge.codeHash())) {
			challenges.countAttempt(challengeId);
			throw wrongCode();
		}
		challenges.markUsed(challengeId);
		return challenge;
	}

	private static ApiException wrongCode() {
		return ApiException.invalid("code_invalid", "This code is wrong or no longer works. Ask for a new one.");
	}

}
