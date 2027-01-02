package com.lookerservice.media.internal.usecase.file;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.domain.MediaFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.models.MediaDetails;

/** What other modules, the website and the app get to see of a file. */
@Component
public class DescribeMedia {

	private static final String PUBLIC_PATH = "/api/public/media/";

	public MediaDetails execute(MediaFile file) {
		var url = file.visibility() == Visibility.PUBLIC ? PUBLIC_PATH + file.id() : null;
		var facts = file.facts();
		return new MediaDetails(file.id(), file.purpose(), file.purpose().kind(), url, facts.type().contentType(),
				facts.sizeBytes(), facts.width(), facts.height(), facts.durationSeconds());
	}

}
