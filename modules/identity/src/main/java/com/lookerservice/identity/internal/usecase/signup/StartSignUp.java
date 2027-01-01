package com.lookerservice.identity.internal.usecase.signup;

import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.IdentityMessages;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.PasswordRule;
import com.lookerservice.identity.internal.domain.PendingSignUp;
import com.lookerservice.identity.internal.domain.PersonName;
import com.lookerservice.identity.internal.domain.SentCode;
import com.lookerservice.identity.internal.persistence.SignUpRepository;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.code.LimitCodes;
import com.lookerservice.identity.internal.usecase.code.PretendToSendCode;
import com.lookerservice.identity.internal.usecase.code.SendCode;
import com.lookerservice.identity.internal.usecase.code.SendMessage;

@Component
public class StartSignUp {

	private final LimitCodes limitCodes;
	private final PasswordEncoder encoder;
	private final TransactionTemplate transaction;
	private final UserRepository users;
	private final SendCode sendCode;
	private final PretendToSendCode pretendToSendCode;
	private final SignUpRepository signUps;
	private final SendMessage sendMessage;

	public StartSignUp(LimitCodes limitCodes, PasswordEncoder encoder, TransactionTemplate transaction,
			UserRepository users, SendCode sendCode, PretendToSendCode pretendToSendCode, SignUpRepository signUps,
			SendMessage sendMessage) {
		this.limitCodes = limitCodes;
		this.encoder = encoder;
		this.transaction = transaction;
		this.users = users;
		this.sendCode = sendCode;
		this.pretendToSendCode = pretendToSendCode;
		this.signUps = signUps;
		this.sendMessage = sendMessage;
	}

	/** When the contact already has an account, its owner gets a message instead of a code. */
	public SentCode execute(Contact contact, String password, PersonName name, String ip) {
		PasswordRule.check(password);
		limitCodes.execute(contact, ip);
		// Always done, so that both cases take the same time.
		var signUp = new PendingSignUp(encoder.encode(password), name);
		return transaction.execute(status -> {
			if (users.find(contact).isPresent()) {
				sendMessage.execute(contact, IdentityMessages.ACCOUNT_EXISTS, Map.of());
				return pretendToSendCode.execute();
			}
			var sent = sendCode.execute(OtpPurpose.SIGN_UP, contact, null);
			signUps.add(sent.challengeId(), signUp);
			return sent;
		});
	}

}
