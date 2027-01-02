package com.lookerservice.provider.internal.web;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.internal.domain.CompanyOverview;
import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.usecase.profile.SaveCompany;
import com.lookerservice.provider.internal.usecase.review.CancelChange;

@RestController
@RequestMapping("/api/companies")
class CompanyController {

	private final SaveCompany saveCompany;
	private final CancelChange cancelChange;

	CompanyController(SaveCompany saveCompany, CancelChange cancelChange) {
		this.saveCompany = saveCompany;
		this.cancelChange = cancelChange;
	}

	@PutMapping("/{id}")
	CompanyOverview save(@PathVariable UUID id, @Valid @RequestBody CompanyRequest request) {
		return saveCompany.execute(id, new Introduction(request.brandName(), request.about(), request.photoId()),
				request.legalName());
	}

	/** Takes back new names that are still waiting for a review. */
	@DeleteMapping("/{id}/requested-change")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void cancelChange(@PathVariable UUID id) {
		cancelChange.execute(ProfileRef.company(id));
	}

}
