package com.lookerservice.media.internal.usecase.file;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.media.internal.persistence.MediaFileRepository;
import com.lookerservice.media.models.MediaDetails;

@Component
public class FindMedia {

	private final MediaFileRepository files;
	private final DescribeMedia describeMedia;

	public FindMedia(MediaFileRepository files, DescribeMedia describeMedia) {
		this.files = files;
		this.describeMedia = describeMedia;
	}

	public List<MediaDetails> execute(Collection<UUID> mediaIds) {
		return files.findReady(mediaIds).stream().map(describeMedia::execute).toList();
	}

}
