package com.lookerservice.identity.internal.usecase.signup;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.domain.ConsentType;
import com.lookerservice.identity.internal.persistence.ConsentRepository;
import com.lookerservice.platform.settings.SettingsApi;
import com.lookerservice.platform.settings.models.Setting;

/** Records that a new user accepted the terms and that their data is stored outside Uganda. */
@Component
public class RecordConsent {

	private final ConsentRepository consents;
	private final SettingsApi settings;
	private final Setting termsVersion;

	public RecordConsent(ConsentRepository consents, SettingsApi settings, Setting termsVersion) {
		this.consents = consents;
		this.settings = settings;
		this.termsVersion = termsVersion;
	}

	@Transactional
	public void execute(UUID userId) {
		var version = settings.text(termsVersion);
		for (var type : ConsentType.values()) {
			consents.add(userId, type, version);
		}
	}

}
