package com.lookerservice.staff.internal.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.PendingSignIn;
import com.lookerservice.staff.internal.domain.SecondFactorSetup;
import com.lookerservice.staff.internal.usecase.invitation.AcceptInvitation;
import com.lookerservice.staff.internal.usecase.invitation.OpenInvitation;
import com.lookerservice.staff.internal.usecase.password.ConfirmPasswordReset;
import com.lookerservice.staff.internal.usecase.password.StartPasswordReset;
import com.lookerservice.staff.internal.usecase.signin.ConfirmSignIn;
import com.lookerservice.staff.internal.usecase.signin.RefreshSession;
import com.lookerservice.staff.internal.usecase.signin.StartSignIn;

/** Everything staff need before they are signed in. Users of the website and app can never sign in here. */
@RestController
@RequestMapping("/api/public/staff")
class StaffSignInController {

	private final StartSignIn startSignIn;
	private final ConfirmSignIn confirmSignIn;
	private final RefreshSession refreshSession;
	private final OpenInvitation openInvitation;
	private final AcceptInvitation acceptInvitation;
	private final StartPasswordReset startPasswordReset;
	private final ConfirmPasswordReset confirmPasswordReset;

	StaffSignInController(StartSignIn startSignIn, ConfirmSignIn confirmSignIn, RefreshSession refreshSession,
			OpenInvitation openInvitation, AcceptInvitation acceptInvitation, StartPasswordReset startPasswordReset,
			ConfirmPasswordReset confirmPasswordReset) {
		this.startSignIn = startSignIn;
		this.confirmSignIn = confirmSignIn;
		this.refreshSession = refreshSession;
		this.openInvitation = openInvitation;
		this.acceptInvitation = acceptInvitation;
		this.startPasswordReset = startPasswordReset;
		this.confirmPasswordReset = confirmPasswordReset;
	}

	@PostMapping("/sign-in")
	PendingSignIn signIn(@Valid @RequestBody StaffSignInRequest request, HttpServletRequest http) {
		return startSignIn.execute(request.email(), request.password(), http.getRemoteAddr());
	}

	@PostMapping("/sign-in/confirm")
	StaffTokensResponse confirmSignIn(@Valid @RequestBody SecondFactorRequest request) {
		return StaffTokensResponse.of(confirmSignIn.execute(request.signInId(), request.code()));
	}

	@PostMapping("/refresh")
	StaffTokensResponse refresh(@Valid @RequestBody StaffRefreshRequest request) {
		return StaffTokensResponse.of(refreshSession.execute(new SecretToken(request.refreshToken())));
	}

	@PostMapping("/invitation")
	SecondFactorSetup openInvitation(@Valid @RequestBody OpenInvitationRequest request, HttpServletRequest http) {
		return openInvitation.execute(new SecretToken(request.token()), http.getRemoteAddr());
	}

	@PostMapping("/invitation/accept")
	JoinedResponse acceptInvitation(@Valid @RequestBody AcceptInvitationRequest request, HttpServletRequest http) {
		var joined = acceptInvitation.execute(new SecretToken(request.token()), request.password(), request.code(),
				http.getRemoteAddr());
		return new JoinedResponse(StaffTokensResponse.of(joined.signedIn()), joined.recoveryCodes().values());
	}

	@PostMapping("/password-reset")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void resetPassword(@Valid @RequestBody StaffEmailRequest request, HttpServletRequest http) {
		startPasswordReset.execute(request.email(), http.getRemoteAddr());
	}

	@PostMapping("/password-reset/confirm")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void confirmPasswordReset(@Valid @RequestBody ResetStaffPasswordRequest request, HttpServletRequest http) {
		confirmPasswordReset.execute(new SecretToken(request.token()), request.newPassword(), request.code(),
				http.getRemoteAddr());
	}

}
