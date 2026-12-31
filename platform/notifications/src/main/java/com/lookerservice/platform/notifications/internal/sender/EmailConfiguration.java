package com.lookerservice.platform.notifications.internal.sender;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.util.StringUtils;

import com.lookerservice.platform.notifications.internal.domain.Channel;

/** Sends real emails once there is an SMTP login. Until then, development writes them to the log. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(EmailProperties.class)
class EmailConfiguration {

	@Bean
	ChannelSender emailSender(JavaMailSender mail, EmailProperties properties,
			@Value("${spring.mail.username:}") String login, Environment environment) {
		if (StringUtils.hasText(login)) {
			return new SmtpEmailSender(mail, properties);
		}
		if (environment.acceptsProfiles(Profiles.of("prod"))) {
			throw new IllegalStateException("Production needs an SMTP login: set SMTP_USER and SMTP_PASSWORD");
		}
		return new LogSender(Channel.EMAIL);
	}

}
