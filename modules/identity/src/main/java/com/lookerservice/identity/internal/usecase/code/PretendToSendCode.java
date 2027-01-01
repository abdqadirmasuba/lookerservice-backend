package com.lookerservice.identity.internal.usecase.code;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.SentCode;

/** Used when no code may be sent. Does the same slow work as SendCode, so the time taken gives nothing away. */
@Component
public class PretendToSendCode {

	private final PasswordEncoder encoder;

	public PretendToSendCode(PasswordEncoder encoder) {
		this.encoder = encoder;
	}

	public SentCode execute() {
		encoder.encode("000000");
		return SentCode.pretend();
	}

}
