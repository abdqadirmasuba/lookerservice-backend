package com.lookerservice.platform.notifications;

import java.util.Map;
import java.util.UUID;

import com.lookerservice.platform.notifications.models.Template;

/**
 * Sends messages. Each method is one channel; call several to use several.
 * <p>
 * The message is saved in the caller's transaction and sent a moment later, so nothing goes out for
 * a change that failed, and a message that fails is tried again.
 */
public interface NotificationsApi {

	void email(String address, Template template, Map<String, ?> values);

	/** @param phone in international form, such as {@code +256700000000} */
	void whatsapp(String phone, Template template, Map<String, ?> values);

	/** Goes to every phone where the user has the app. Does nothing when there is none. */
	void push(UUID userId, Template template, Map<String, ?> values);

	/** Appears in the user's list of notifications on the website and app. */
	void inApp(UUID userId, Template template, Map<String, ?> values);

	/** Removes a user's in-app messages and devices. Call this when their account is deleted. */
	void forget(UUID userId);

}
