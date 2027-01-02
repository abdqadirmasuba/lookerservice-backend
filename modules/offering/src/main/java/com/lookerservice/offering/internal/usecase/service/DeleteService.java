package com.lookerservice.offering.internal.usecase.service;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.media.MediaApi;
import com.lookerservice.offering.internal.persistence.PortfolioRepository;
import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;

/** Together with its photos and videos. */
@Component
public class DeleteService {

	private final ProviderServiceRepository services;
	private final PortfolioRepository portfolio;
	private final MediaApi media;

	public DeleteService(ProviderServiceRepository services, PortfolioRepository portfolio, MediaApi media) {
		this.services = services;
		this.portfolio = portfolio;
		this.media = media;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void execute(UUID id) {
		portfolio.find(id).forEach(item -> media.remove(item.mediaId()));
		services.delete(id);
	}

}
