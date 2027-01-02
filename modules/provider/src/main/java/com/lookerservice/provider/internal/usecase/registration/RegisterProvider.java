package com.lookerservice.provider.internal.usecase.registration;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.identity.IdentityApi;
import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.membership.MembershipApi;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.domain.LegalName;
import com.lookerservice.provider.internal.domain.OwnedProfile;
import com.lookerservice.provider.internal.domain.RegistrationKind;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.usecase.profile.ChangePhoto;
import com.lookerservice.provider.internal.usecase.view.ShowOwned;
import com.lookerservice.provider.models.ProviderKind;

/** Starts a draft. The owner fills in the rest step by step, also on another device. */
@Component
public class RegisterProvider {

	private final SecurityApi security;
	private final IdentityApi identity;
	private final MembershipApi membership;
	private final MediaApi media;
	private final TransactionTemplate transaction;
	private final ProviderRepository providers;
	private final CompanyRepository companies;
	private final ChangePhoto changePhoto;
	private final ShowOwned showOwned;
	private final AuditApi audit;

	public RegisterProvider(SecurityApi security, IdentityApi identity, MembershipApi membership, MediaApi media,
			TransactionTemplate transaction, ProviderRepository providers, CompanyRepository companies,
			ChangePhoto changePhoto, ShowOwned showOwned, AuditApi audit) {
		this.security = security;
		this.identity = identity;
		this.membership = membership;
		this.media = media;
		this.transaction = transaction;
		this.providers = providers;
		this.companies = companies;
		this.changePhoto = changePhoto;
		this.showOwned = showOwned;
		this.audit = audit;
	}

	/** @param legalName only used for a company; can be null */
	public OwnedProfile execute(RegistrationKind kind, Introduction introduction, String legalName) {
		var userId = security.requireAccount().id();
		if (!identity.findUser(userId).orElseThrow().hasFullName()) {
			throw ApiException.conflict("full_name_needed", "Add your last name to your profile first.");
		}
		if (introduction.photoId() != null) {
			media.receive(List.of(introduction.photoId()), userId, MediaPurpose.PROFILE_PHOTO);
		}
		return transaction.execute(status -> {
			var profile = kind == RegistrationKind.COMPANY ? addCompany(introduction, legalName) : addProvider(kind, introduction);
			membership.addOwner(userId, profile);
			changePhoto.execute(profile, null, introduction.photoId(), userId);
			audit.record(profile.type().name().toLowerCase() + ".registered", profile.type().name().toLowerCase(), profile.id(),
					null, Map.of("kind", kind, "name", introduction.name()));
			return showOwned.execute();
		});
	}

	private ProfileRef addProvider(RegistrationKind kind, Introduction introduction) {
		var id = providers.add(ProviderKind.valueOf(kind.name()), null, introduction.name());
		providers.changeIntroduction(id, introduction, introduction.hasPhoneNumber());
		return ProfileRef.provider(id);
	}

	/** Its first business carries the brand name until the owner changes it. */
	private ProfileRef addCompany(Introduction introduction, String legalName) {
		var id = companies.add(introduction.name());
		companies.changeIntroduction(id, introduction, LegalName.clean(legalName), introduction.hasPhoneNumber());
		providers.add(ProviderKind.BUSINESS, id, introduction.name());
		return ProfileRef.company(id);
	}

}
