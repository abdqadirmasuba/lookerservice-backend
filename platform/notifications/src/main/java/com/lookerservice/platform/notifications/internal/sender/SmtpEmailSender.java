package com.lookerservice.platform.notifications.internal.sender;

import java.nio.charset.StandardCharsets;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;

/** Sends plain text emails through the SMTP server set in spring.mail. */
class SmtpEmailSender implements ChannelSender {

	private final JavaMailSender mail;
	private final EmailProperties properties;

	SmtpEmailSender(JavaMailSender mail, EmailProperties properties) {
		this.mail = mail;
		this.properties = properties;
	}

	@Override
	public Channel channel() {
		return Channel.EMAIL;
	}

	@Override
	public void send(OutgoingMessage message) throws Exception {
		var email = mail.createMimeMessage();
		var helper = new MimeMessageHelper(email, StandardCharsets.UTF_8.name());
		helper.setFrom(properties.from(), properties.fromName());
		helper.setTo(message.destination());
		helper.setSubject(message.title());
		helper.setText(message.body());
		mail.send(email);
	}

}
