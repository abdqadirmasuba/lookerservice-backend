package com.lookerservice.identity.internal.usecase.signup;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.domain.ContactKind;
import com.lookerservice.identity.internal.domain.NewUser;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.SignedIn;
import com.lookerservice.identity.internal.persistence.SignUpRepository;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.code.CheckCode;
import com.lookerservice.identity.internal.usecase.signin.OpenSession;
import com.lookerservice.platform.errors.ApiException;

@Component
public class ConfirmSignUp {

	private final CheckCode checkCode;
	private final UserRepository users;
	private final SignUpRepository signUps;
	private final RecordConsent recordConsent;
	private final OpenSession openSession;

	public ConfirmSignUp(CheckCode checkCode, UserRepository users, SignUpRepository signUps,
			RecordConsent recordConsent, OpenSession openSession) {
		this.checkCode = checkCode;
		this.users = users;
		this.signUps = signUps;
		this.recordConsent = recordConsent;
		this.openSession = openSession;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public SignedIn execute(UUID challengeId, String code, String device) {
		var contact = checkCode.execute(challengeId, OtpPurpose.SIGN_UP, code).contact();
		if (users.find(contact).isPresent()) {
			throw ApiException.conflict("account_exists", "This contact already has an account. Please sign in.");
		}
		var signUp = signUps.take(challengeId);
		var user = users.add(new NewUser(contact.kind() == ContactKind.EMAIL ? contact.value() : null,
				contact.kind() == ContactKind.PHONE ? contact.value() : null, signUp.passwordHash(), null,
				signUp.name().first(), signUp.name().last()));
		recordConsent.execute(user.id());
		return openSession.execute(user.id(), device);
	}

}
