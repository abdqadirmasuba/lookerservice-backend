package com.lookerservice.platform.notifications.internal;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.notifications.NotificationsApi;
import com.lookerservice.platform.notifications.internal.usecase.AddInAppMessage;
import com.lookerservice.platform.notifications.internal.usecase.ForgetUser;
import com.lookerservice.platform.notifications.internal.usecase.SendEmail;
import com.lookerservice.platform.notifications.internal.usecase.SendPush;
import com.lookerservice.platform.notifications.internal.usecase.SendWhatsapp;
import com.lookerservice.platform.notifications.models.Template;

@Component
class NotificationsApiImpl implements NotificationsApi {

	private final SendEmail sendEmail;
	private final SendWhatsapp sendWhatsapp;
	private final SendPush sendPush;
	private final AddInAppMessage addInAppMessage;
	private final ForgetUser forgetUser;

	NotificationsApiImpl(SendEmail sendEmail, SendWhatsapp sendWhatsapp, SendPush sendPush,
			AddInAppMessage addInAppMessage, ForgetUser forgetUser) {
		this.sendEmail = sendEmail;
		this.sendWhatsapp = sendWhatsapp;
		this.sendPush = sendPush;
		this.addInAppMessage = addInAppMessage;
		this.forgetUser = forgetUser;
	}

	@Override
	public void email(String address, Template template, Map<String, ?> values) {
		sendEmail.execute(address, template, values);
	}

	@Override
	public void whatsapp(String phone, Template template, Map<String, ?> values) {
		sendWhatsapp.execute(phone, template, values);
	}

	@Override
	public void push(UUID userId, Template template, Map<String, ?> values) {
		sendPush.execute(userId, template, values);
	}

	@Override
	public void inApp(UUID userId, Template template, Map<String, ?> values) {
		addInAppMessage.execute(userId, template, values);
	}

	@Override
	public void forget(UUID userId) {
		forgetUser.execute(userId);
	}

}
