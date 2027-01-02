package com.lookerservice.staff.internal.usecase.invitation;

import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.SecondFactorSecret;
import com.lookerservice.staff.internal.domain.SecondFactorSetup;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.CheckLink;

/** First step of joining: shows what to scan with the authenticator app. */
@Component
public class OpenInvitation {

	private final CheckLink checkLink;
	private final StaffRepository staff;
	private final TextEncryptor encryptor;

	public OpenInvitation(CheckLink checkLink, StaffRepository staff, TextEncryptor encryptor) {
		this.checkLink = checkLink;
		this.staff = staff;
		this.encryptor = encryptor;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public SecondFactorSetup execute(SecretToken token, String ip) {
		var invited = staff.find(checkLink.execute(token, LinkPurpose.INVITATION, ip)).orElseThrow();
		// A new secret each time, so a secret seen by someone else earlier is worthless.
		var secret = SecondFactorSecret.create();
		staff.changeSecondFactor(invited.id(), encryptor.encrypt(secret.value()));
		return new SecondFactorSetup(invited.name(), invited.email(), secret.value(), secret.uri(invited.email()));
	}

}
