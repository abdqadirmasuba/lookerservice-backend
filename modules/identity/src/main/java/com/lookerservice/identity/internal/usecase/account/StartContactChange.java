package com.lookerservice.identity.internal.usecase.account;

import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.IdentityMessages;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.SentCode;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.code.LimitCodes;
import com.lookerservice.identity.internal.usecase.code.PretendToSendCode;
import com.lookerservice.identity.internal.usecase.code.SendCode;
import com.lookerservice.identity.internal.usecase.code.SendMessage;
import com.lookerservice.platform.security.SecurityApi;

/** Adds or replaces the user's email or phone number. Nothing changes until the code is entered. */
@Component
public class StartContactChange {

	private final SecurityApi security;
	private final ConfirmPerson confirmPerson;
	private final LimitCodes limitCodes;
	private final TransactionTemplate transaction;
	private final UserRepository users;
	private final SendCode sendCode;
	private final PretendToSendCode pretendToSendCode;
	private final SendMessage sendMessage;

	public StartContactChange(SecurityApi security, ConfirmPerson confirmPerson, LimitCodes limitCodes,
			TransactionTemplate transaction, UserRepository users, SendCode sendCode,
			PretendToSendCode pretendToSendCode, SendMessage sendMessage) {
		this.security = security;
		this.confirmPerson = confirmPerson;
		this.limitCodes = limitCodes;
		this.transaction = transaction;
		this.users = users;
		this.sendCode = sendCode;
		this.pretendToSendCode = pretendToSendCode;
		this.sendMessage = sendMessage;
	}

	/** Asks for the password or Google first, because a new contact can be used to reset the password. */
	public SentCode execute(Contact contact, String password, String googleIdToken, String ip) {
		var userId = security.requireAccount().id();
		confirmPerson.execute(userId, password, googleIdToken);
		limitCodes.execute(contact, ip);
		return transaction.execute(status -> {
			if (users.find(contact).isPresent()) {
				sendMessage.execute(contact, IdentityMessages.ACCOUNT_EXISTS, Map.of());
				return pretendToSendCode.execute();
			}
			return sendCode.execute(OtpPurpose.CHANGE_CONTACT, contact, userId);
		});
	}

}
