package com.lookerservice.identity.internal.usecase.account;

import java.util.Map;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.domain.ContactKind;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.User;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.code.CheckCode;
import com.lookerservice.identity.models.UserPhoneChanged;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class ConfirmContactChange {

	private final SecurityApi security;
	private final CheckCode checkCode;
	private final UserRepository users;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;
	private final GetProfile getProfile;

	public ConfirmContactChange(SecurityApi security, CheckCode checkCode, UserRepository users, AuditApi audit,
			ApplicationEventPublisher events, GetProfile getProfile) {
		this.security = security;
		this.checkCode = checkCode;
		this.users = users;
		this.audit = audit;
		this.events = events;
		this.getProfile = getProfile;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public User execute(UUID challengeId, String code) {
		var userId = security.requireAccount().id();
		var challenge = checkCode.execute(challengeId, OtpPurpose.CHANGE_CONTACT, code);
		if (!userId.equals(challenge.userId())) {
			throw ApiException.forbidden("not_allowed", "You are not allowed to do this.");
		}
		if (users.find(challenge.contact()).isPresent()) {
			throw ApiException.conflict("account_exists", "This contact already has an account.");
		}
		users.changeContact(userId, challenge.contact());
		// The log can never be changed, so it does not hold the email or phone number itself.
		audit.record("user.contact_changed", "user", userId, null, Map.of("kind", challenge.contact().kind()));
		if (challenge.contact().kind() == ContactKind.PHONE) {
			events.publishEvent(new UserPhoneChanged(userId));
		}
		return getProfile.execute();
	}

}
