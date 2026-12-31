package com.lookerservice.platform.notifications.internal.sender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.ArrayList;
import java.util.List;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mock.env.MockEnvironment;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;

/** Sends nothing: the emails are kept in a list. */
class EmailTests {

	private final List<MimeMessage> sent = new ArrayList<>();

	private final JavaMailSenderImpl mail = new JavaMailSenderImpl() {
		@Override
		protected void doSend(MimeMessage[] messages, Object[] originals) {
			sent.addAll(List.of(messages));
		}
	};

	private final EmailProperties properties = new EmailProperties("no-reply@example.com", "LookerService");
	private final EmailConfiguration configuration = new EmailConfiguration();

	@Test
	void sendsThroughSmtpWhenThereIsALogin() throws Exception {
		var sender = configuration.emailSender(mail, properties, "login", new MockEnvironment());
		sender.send(new OutgoingMessage(Channel.EMAIL, "amina@example.com", "welcome", "Karibu – welcome", "Your code is 123456.", List.of()));

		var email = sent.getFirst();
		assertThat(email.getFrom()).containsExactly(new InternetAddress("no-reply@example.com"));
		assertThat(((InternetAddress) email.getFrom()[0]).getPersonal()).isEqualTo("LookerService");
		assertThat(email.getAllRecipients()).containsExactly(new InternetAddress("amina@example.com"));
		assertThat(email.getSubject()).isEqualTo("Karibu – welcome");
		assertThat(email.getContent()).isEqualTo("Your code is 123456.");
	}

	@Test
	void withoutALoginOnlyDevelopmentStarts() throws Exception {
		var sender = configuration.emailSender(mail, properties, "", new MockEnvironment());
		sender.send(new OutgoingMessage(Channel.EMAIL, "amina@example.com", "welcome", "Welcome", "Hello.", List.of()));
		assertThat(sent).isEmpty();

		var production = new MockEnvironment();
		production.setActiveProfiles("prod");
		assertThatIllegalStateException().isThrownBy(() -> configuration.emailSender(mail, properties, "", production))
				.withMessageContaining("SMTP_USER");
	}

}
