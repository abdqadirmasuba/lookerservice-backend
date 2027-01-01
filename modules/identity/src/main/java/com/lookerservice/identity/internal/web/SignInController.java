package com.lookerservice.identity.internal.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.PersonName;
import com.lookerservice.identity.internal.domain.RefreshToken;
import com.lookerservice.identity.internal.domain.SentCode;
import com.lookerservice.identity.internal.usecase.password.ConfirmPasswordReset;
import com.lookerservice.identity.internal.usecase.password.StartPasswordReset;
import com.lookerservice.identity.internal.usecase.signin.RefreshSession;
import com.lookerservice.identity.internal.usecase.signin.SignIn;
import com.lookerservice.identity.internal.usecase.signin.SignInWithGoogle;
import com.lookerservice.identity.internal.usecase.signup.ConfirmSignUp;
import com.lookerservice.identity.internal.usecase.signup.StartSignUp;

/**
 * Everything someone needs before they are signed in. The website and the mobile app use the same endpoints.
 * Do not send an Authorization header here: an expired token would be refused.
 */
@RestController
@RequestMapping("/api/public/identity")
class SignInController {

	private final StartSignUp startSignUp;
	private final ConfirmSignUp confirmSignUp;
	private final SignIn signIn;
	private final SignInWithGoogle signInWithGoogle;
	private final RefreshSession refreshSession;
	private final StartPasswordReset startPasswordReset;
	private final ConfirmPasswordReset confirmPasswordReset;

	SignInController(StartSignUp startSignUp, ConfirmSignUp confirmSignUp, SignIn signIn,
			SignInWithGoogle signInWithGoogle, RefreshSession refreshSession, StartPasswordReset startPasswordReset,
			ConfirmPasswordReset confirmPasswordReset) {
		this.startSignUp = startSignUp;
		this.confirmSignUp = confirmSignUp;
		this.signIn = signIn;
		this.signInWithGoogle = signInWithGoogle;
		this.refreshSession = refreshSession;
		this.startPasswordReset = startPasswordReset;
		this.confirmPasswordReset = confirmPasswordReset;
	}

	@PostMapping("/sign-up")
	SentCode signUp(@Valid @RequestBody SignUpRequest request, HttpServletRequest http) {
		return startSignUp.execute(Contact.parse(request.contact()), request.password(),
				new PersonName(request.firstName(), request.lastName()), http.getRemoteAddr());
	}

	@PostMapping("/sign-up/confirm")
	TokensResponse confirmSignUp(@Valid @RequestBody ConfirmCodeRequest request) {
		return TokensResponse.of(confirmSignUp.execute(request.challengeId(), request.code(), request.device()));
	}

	@PostMapping("/sign-in")
	TokensResponse signIn(@Valid @RequestBody SignInRequest request, HttpServletRequest http) {
		return TokensResponse.of(signIn.execute(Contact.parse(request.contact()), request.password(), request.device(),
				http.getRemoteAddr()));
	}

	@PostMapping("/google")
	GoogleResponse google(@Valid @RequestBody GoogleRequest request, HttpServletRequest http) {
		var result = signInWithGoogle.execute(request.idToken(), request.consented(),
				request.device(), http.getRemoteAddr());
		return new GoogleResponse(TokensResponse.of(result.signedIn()), result.newAccount());
	}

	@PostMapping("/refresh")
	TokensResponse refresh(@Valid @RequestBody RefreshRequest request) {
		return TokensResponse.of(refreshSession.execute(new RefreshToken(request.refreshToken())));
	}

	@PostMapping("/password-reset")
	SentCode resetPassword(@Valid @RequestBody ContactRequest request, HttpServletRequest http) {
		return startPasswordReset.execute(Contact.parse(request.contact()), http.getRemoteAddr());
	}

	@PostMapping("/password-reset/confirm")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void confirmPasswordReset(@Valid @RequestBody ResetPasswordRequest request) {
		confirmPasswordReset.execute(request.challengeId(), request.code(), request.newPassword());
	}

}
