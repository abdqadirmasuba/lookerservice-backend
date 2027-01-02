package com.lookerservice.provider.internal.usecase.profile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.internal.domain.CompanyOverview;
import com.lookerservice.provider.internal.domain.EditRules;
import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.domain.LegalName;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.internal.usecase.access.LockCompany;
import com.lookerservice.provider.internal.usecase.listing.AnnounceChanges;
import com.lookerservice.provider.internal.usecase.review.RequestChange;
import com.lookerservice.provider.internal.usecase.view.ShowCompany;
import com.lookerservice.provider.models.RequestedChange;

/** The names, description and photo of a company. After approval, new names wait for a review. */
@Component
public class SaveCompany {

	private final CheckManager checkManager;
	private final MediaApi media;
	private final TransactionTemplate transaction;
	private final LockCompany lockCompany;
	private final CompanyRepository companies;
	private final ProviderRepository providers;
	private final ChangePhoto changePhoto;
	private final RequestChange requestChange;
	private final AnnounceChanges announceChanges;
	private final ShowCompany showCompany;

	public SaveCompany(CheckManager checkManager, MediaApi media, TransactionTemplate transaction,
			LockCompany lockCompany, CompanyRepository companies, ProviderRepository providers, ChangePhoto changePhoto,
			RequestChange requestChange, AnnounceChanges announceChanges, ShowCompany showCompany) {
		this.checkManager = checkManager;
		this.media = media;
		this.transaction = transaction;
		this.lockCompany = lockCompany;
		this.companies = companies;
		this.providers = providers;
		this.changePhoto = changePhoto;
		this.requestChange = requestChange;
		this.announceChanges = announceChanges;
		this.showCompany = showCompany;
	}

	/** @param legalName null when it is not filled in yet */
	public CompanyOverview execute(UUID companyId, Introduction introduction, String legalName) {
		var profile = ProfileRef.company(companyId);
		var userId = checkManager.execute(profile);
		var photoId = introduction.photoId();
		if (photoId != null && !photoId.equals(companies.find(companyId).orElseThrow().photoId())) {
			media.receive(List.of(photoId), userId, MediaPurpose.PROFILE_PHOTO);
		}
		return transaction.execute(status -> {
			var company = lockCompany.execute(companyId);
			EditRules.checkEditable(company.status());
			var brandName = introduction.name();
			var newLegalName = LegalName.clean(legalName);
			var sameBrandName = brandName.equals(company.brandName());
			var sameLegalName = Objects.equals(newLegalName, company.legalName());
			if (!(sameBrandName && sameLegalName) && EditRules.needsReview(company.status())) {
				var requested = newLegalName;
				if (requested == null) {
					throw ApiException.invalid("legal_name_needed", "A company needs its legal name.");
				}
				requestChange.execute(profile, change -> new RequestedChange(null,
						sameBrandName ? change.name() : introduction.name(),
						sameLegalName ? change.legalName() : requested, null, null, null));
				brandName = company.brandName();
				newLegalName = company.legalName();
			}
			var saved = new Introduction(brandName, introduction.about(), photoId);
			var savedLegalName = newLegalName;
			var sameText = brandName.equals(company.brandName()) && Objects.equals(saved.about(), company.about());
			announceChanges.execute(providers.findIdsOfCompany(companyId), () -> companies.changeIntroduction(companyId, saved,
					savedLegalName, sameText ? company.flagged() : saved.hasPhoneNumber()));
			changePhoto.execute(profile, company.photoId(), photoId, userId);
			return showCompany.execute(companyId);
		});
	}

}
