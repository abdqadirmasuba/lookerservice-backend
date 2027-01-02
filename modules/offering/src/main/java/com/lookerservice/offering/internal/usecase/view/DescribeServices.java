package com.lookerservice.offering.internal.usecase.view;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.lookerservice.catalog.CatalogApi;
import com.lookerservice.catalog.models.ServiceDetails;
import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaDetails;
import com.lookerservice.offering.internal.domain.SavedItem;
import com.lookerservice.offering.internal.domain.SavedService;
import com.lookerservice.offering.internal.persistence.PortfolioRepository;
import com.lookerservice.offering.models.OfferedService;
import com.lookerservice.offering.models.PortfolioItem;

/** Adds the names from the catalog, and the photos and videos. */
@Component
public class DescribeServices {

	private final CatalogApi catalog;
	private final PortfolioRepository portfolio;
	private final MediaApi media;

	public DescribeServices(CatalogApi catalog, PortfolioRepository portfolio, MediaApi media) {
		this.catalog = catalog;
		this.portfolio = portfolio;
		this.media = media;
	}

	public List<OfferedService> execute(List<SavedService> saved) {
		var services = catalog.findServices(saved.stream().map(SavedService::serviceId).toList()).stream()
				.collect(Collectors.toMap(ServiceDetails::id, service -> service));
		var items = portfolio.find(saved.stream().map(SavedService::id).toList());
		var files = media.findAll(items.values().stream().flatMap(List::stream).map(SavedItem::mediaId).toList()).stream()
				.collect(Collectors.toMap(MediaDetails::id, file -> file));
		return saved.stream().map(offered -> {
			var service = services.get(offered.serviceId());
			var shown = items.getOrDefault(offered.id(), List.of()).stream().filter(item -> files.containsKey(item.mediaId()))
					.map(item -> new PortfolioItem(files.get(item.mediaId()), item.caption())).toList();
			return new OfferedService(offered.id(), offered.providerId(), service.id(), service.name(), service.slug(),
					service.groupId(), service.groupName(), offered.description(), offered.price(), shown,
					offered.statusAs(service));
		}).toList();
	}

}
