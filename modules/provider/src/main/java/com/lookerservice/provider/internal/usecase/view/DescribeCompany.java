package com.lookerservice.provider.internal.usecase.view;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaDetails;
import com.lookerservice.provider.internal.persistence.CompanyRepository;
import com.lookerservice.provider.models.CompanyDetails;

@Component
public class DescribeCompany {

	private final CompanyRepository companies;
	private final MediaApi media;

	public DescribeCompany(CompanyRepository companies, MediaApi media) {
		this.companies = companies;
		this.media = media;
	}

	public Optional<CompanyDetails> execute(UUID companyId) {
		return companies.find(companyId).map(company -> {
			var photoUrl = company.photoId() == null ? null : media.find(company.photoId()).map(MediaDetails::url).orElse(null);
			return new CompanyDetails(company.id(), company.brandName(), company.legalName(), company.slug(),
					company.about(), company.photoId(), photoUrl, company.status(), company.closed());
		});
	}

}
