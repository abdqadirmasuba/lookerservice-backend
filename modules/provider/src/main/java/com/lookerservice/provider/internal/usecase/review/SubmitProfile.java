package com.lookerservice.provider.internal.usecase.review;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.internal.domain.Completeness;
import com.lookerservice.provider.internal.domain.ProfilePart;
import com.lookerservice.provider.internal.usecase.access.LockCompany;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.internal.usecase.view.DescribeCompany;
import com.lookerservice.provider.internal.usecase.view.DescribeProviders;
import com.lookerservice.provider.models.ReviewStatus;

/** Sends a provider or company to the reviewers, for the first time or after changes they asked for. */
@Component
public class SubmitProfile {

	private final DescribeProviders describeProviders;
	private final DescribeCompany describeCompany;
	private final LockProvider lockProvider;
	private final LockCompany lockCompany;
	private final ChangeStatus changeStatus;

	public SubmitProfile(DescribeProviders describeProviders, DescribeCompany describeCompany,
			LockProvider lockProvider, LockCompany lockCompany, ChangeStatus changeStatus) {
		this.describeProviders = describeProviders;
		this.describeCompany = describeCompany;
		this.lockProvider = lockProvider;
		this.lockCompany = lockCompany;
		this.changeStatus = changeStatus;
	}

	@Transactional
	public void execute(ProfileRef profile) {
		if (profile.type() == ProfileType.COMPANY) {
			lockCompany.execute(profile.id());
			checkComplete(Completeness.missing(describeCompany.execute(profile.id()).orElseThrow()));
		}
		else {
			lockProvider.execute(profile.id());
			checkComplete(Completeness.missing(describeProviders.execute(List.of(profile.id())).getFirst()));
		}
		changeStatus.execute(profile, ReviewStatus.IN_REVIEW);
	}

	private static void checkComplete(List<ProfilePart> missing) {
		if (!missing.isEmpty()) {
			var problem = ApiException.conflict("profile_incomplete", "Some parts are not filled in yet.");
			problem.getBody().setProperty("missing", missing);
			throw problem;
		}
	}

}
