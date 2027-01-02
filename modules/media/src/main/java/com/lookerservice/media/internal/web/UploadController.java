package com.lookerservice.media.internal.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.media.internal.usecase.upload.StartUploads;
import com.lookerservice.platform.security.SecurityApi;

@RestController
class UploadController {

	private final SecurityApi security;
	private final StartUploads startUploads;

	UploadController(SecurityApi security, StartUploads startUploads) {
		this.security = security;
		this.startUploads = startUploads;
	}

	/** Answers in the order of the request. Afterwards, send the media ids together with the other data. */
	@PostMapping("/api/media/uploads")
	@ResponseStatus(HttpStatus.CREATED)
	List<UploadResponse> start(@Valid @RequestBody StartUploadsRequest request) {
		var files = request.files().stream().map(FileRequest::toFile).toList();
		return startUploads.execute(security.requireAccount().id(), files).stream().map(UploadResponse::of).toList();
	}

}
