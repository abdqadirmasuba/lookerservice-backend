package com.lookerservice.identity.internal.usecase.password;

import org.springframework.stereotype.Component;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.SentCode;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.code.LimitCodes;
import com.lookerservice.identity.internal.usecase.code.PretendToSendCode;
import com.lookerservice.identity.internal.usecase.code.SendCode;

@Component
public class StartPasswordReset {

	private final LimitCodes limitCodes;
	private final UserRepository users;
	private final SendCode sendCode;
	private final PretendToSendCode pretendToSendCode;

	public StartPasswordReset(LimitCodes limitCodes, UserRepository users, SendCode sendCode,
			PretendToSendCode pretendToSendCode) {
		this.limitCodes = limitCodes;
		this.users = users;
		this.sendCode = sendCode;
		this.pretendToSendCode = pretendToSendCode;
	}

	/** Someone who signed up with Google can also use this, to get a password. */
	public SentCode execute(Contact contact, String ip) {
		limitCodes.execute(contact, ip);
		return users.find(contact)
				.map(user -> sendCode.execute(OtpPurpose.RESET_PASSWORD, contact, user.id()))
				.orElseGet(pretendToSendCode::execute);
	}

}
