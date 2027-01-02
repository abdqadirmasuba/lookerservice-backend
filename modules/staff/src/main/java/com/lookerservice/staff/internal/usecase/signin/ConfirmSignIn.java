package com.lookerservice.staff.internal.usecase.signin;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.staff.internal.domain.SignedIn;
import com.lookerservice.staff.internal.domain.StaffUser;
import com.lookerservice.staff.internal.persistence.PendingSignInRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;

/** Second step: the code from the authenticator app, or a recovery code. */
@Component
public class ConfirmSignIn {

	private final PendingSignInRepository signIns;
	private final CheckSecondFactor checkSecondFactor;
	private final StaffRepository staff;
	private final OpenSession openSession;
	private final AuditApi audit;

	public ConfirmSignIn(PendingSignInRepository signIns, CheckSecondFactor checkSecondFactor, StaffRepository staff,
			OpenSession openSession, AuditApi audit) {
		this.signIns = signIns;
		this.checkSecondFactor = checkSecondFactor;
		this.staff = staff;
		this.openSession = openSession;
		this.audit = audit;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public SignedIn execute(UUID signInId, String code) {
		var staffId = signIns.lock(signInId).orElseThrow(ConfirmSignIn::tooLate);
		checkSecondFactor.execute(staffId, code);
		staff.find(staffId).filter(StaffUser::isActive).orElseThrow(ConfirmSignIn::tooLate);
		signIns.deleteAll(staffId);
		audit.record("staff.signed_in", "staff", staffId, null, null);
		return openSession.execute(staffId);
	}

	private static ApiException tooLate() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "sign_in_expired", "This took too long. Please sign in again.");
	}

}
