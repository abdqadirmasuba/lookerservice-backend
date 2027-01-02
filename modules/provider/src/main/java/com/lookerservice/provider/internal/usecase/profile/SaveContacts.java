package com.lookerservice.provider.internal.usecase.profile;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.provider.internal.domain.ContactRules;
import com.lookerservice.provider.internal.domain.EditRules;
import com.lookerservice.provider.internal.domain.ProviderOverview;
import com.lookerservice.provider.internal.persistence.ContactRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.internal.usecase.listing.AnnounceChanges;
import com.lookerservice.provider.internal.usecase.view.ShowProvider;
import com.lookerservice.provider.models.ProviderContact;

/** Replaces all contacts. The first one of each kind is the one clients get. */
@Component
public class SaveContacts {

	private final CheckManager checkManager;
	private final LockProvider lockProvider;
	private final ContactRepository contacts;
	private final AnnounceChanges announceChanges;
	private final AuditApi audit;
	private final ShowProvider showProvider;

	public SaveContacts(CheckManager checkManager, LockProvider lockProvider, ContactRepository contacts,
			AnnounceChanges announceChanges, AuditApi audit, ShowProvider showProvider) {
		this.checkManager = checkManager;
		this.lockProvider = lockProvider;
		this.contacts = contacts;
		this.announceChanges = announceChanges;
		this.audit = audit;
		this.showProvider = showProvider;
	}

	/** @param added contacts as the owner typed them */
	@Transactional
	public ProviderOverview execute(UUID providerId, List<ProviderContact> added) {
		checkManager.execute(ProfileRef.provider(providerId));
		EditRules.checkEditable(lockProvider.execute(providerId).status());
		var before = contacts.find(providerId);
		var after = added.stream().map(contact -> ContactRules.clean(contact.channel(), contact.value())).distinct().toList();
		if (!after.equals(before)) {
			announceChanges.execute(List.of(providerId), () -> contacts.save(providerId, after));
			audit.record("provider.contacts_changed", "provider", providerId, before, after);
		}
		return showProvider.execute(providerId);
	}

}
