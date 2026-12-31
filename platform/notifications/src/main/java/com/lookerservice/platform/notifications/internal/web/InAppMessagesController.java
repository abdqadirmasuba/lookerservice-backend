package com.lookerservice.platform.notifications.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.platform.notifications.internal.domain.InAppMessage;
import com.lookerservice.platform.notifications.internal.usecase.CountUnreadMessages;
import com.lookerservice.platform.notifications.internal.usecase.ListInAppMessages;
import com.lookerservice.platform.notifications.internal.usecase.MarkAllMessagesRead;
import com.lookerservice.platform.notifications.internal.usecase.MarkMessageRead;

/** The signed-in user's own messages. */
@RestController
class InAppMessagesController {

	private final ListInAppMessages listInAppMessages;
	private final CountUnreadMessages countUnreadMessages;
	private final MarkMessageRead markMessageRead;
	private final MarkAllMessagesRead markAllMessagesRead;

	InAppMessagesController(ListInAppMessages listInAppMessages, CountUnreadMessages countUnreadMessages,
			MarkMessageRead markMessageRead, MarkAllMessagesRead markAllMessagesRead) {
		this.listInAppMessages = listInAppMessages;
		this.countUnreadMessages = countUnreadMessages;
		this.markMessageRead = markMessageRead;
		this.markAllMessagesRead = markAllMessagesRead;
	}

	/** Newest first. */
	@GetMapping("/api/notifications")
	List<InAppMessage> list(@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return listInAppMessages.execute(page, size);
	}

	@GetMapping("/api/notifications/unread")
	UnreadCount unread() {
		return new UnreadCount(countUnreadMessages.execute());
	}

	@PostMapping("/api/notifications/{id}/read")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void read(@PathVariable UUID id) {
		markMessageRead.execute(id);
	}

	@PostMapping("/api/notifications/read")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void readAll() {
		markAllMessagesRead.execute();
	}

}
