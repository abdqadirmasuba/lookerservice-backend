package com.lookerservice.identity.internal.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.PersonName;
import com.lookerservice.identity.internal.domain.SentCode;
import com.lookerservice.identity.internal.usecase.account.ChangeName;
import com.lookerservice.identity.internal.usecase.account.ConfirmContactChange;
import com.lookerservice.identity.internal.usecase.account.DeleteAccount;
import com.lookerservice.identity.internal.usecase.account.GetProfile;
import com.lookerservice.identity.internal.usecase.account.StartContactChange;
import com.lookerservice.identity.internal.usecase.password.ChangePassword;
import com.lookerservice.identity.internal.usecase.signin.SignOut;

/** The signed-in user's own account. */
@RestController
@RequestMapping("/api/me")
class MyAccountController {

	private final GetProfile getProfile;
	private final ChangeName changeName;
	private final ChangePassword changePassword;
	private final StartContactChange startContactChange;
	private final ConfirmContactChange confirmContactChange;
	private final SignOut signOut;
	private final DeleteAccount deleteAccount;

	MyAccountController(GetProfile getProfile, ChangeName changeName, ChangePassword changePassword,
			StartContactChange startContactChange, ConfirmContactChange confirmContactChange, SignOut signOut,
			DeleteAccount deleteAccount) {
		this.getProfile = getProfile;
		this.changeName = changeName;
		this.changePassword = changePassword;
		this.startContactChange = startContactChange;
		this.confirmContactChange = confirmContactChange;
		this.signOut = signOut;
		this.deleteAccount = deleteAccount;
	}

	@GetMapping
	ProfileResponse profile() {
		return ProfileResponse.of(getProfile.execute());
	}

	@PutMapping("/name")
	ProfileResponse changeName(@Valid @RequestBody ChangeNameRequest request) {
		return ProfileResponse.of(changeName.execute(new PersonName(request.firstName(), request.lastName())));
	}

	@PutMapping("/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
		changePassword.execute(request.currentPassword(), request.newPassword());
	}

	@PostMapping("/contact")
	SentCode changeContact(@Valid @RequestBody ChangeContactRequest request, HttpServletRequest http) {
		return startContactChange.execute(Contact.parse(request.contact()), request.password(), request.googleIdToken(),
				http.getRemoteAddr());
	}

	@PostMapping("/contact/confirm")
	ProfileResponse confirmContactChange(@Valid @RequestBody ConfirmCodeRequest request) {
		return ProfileResponse.of(confirmContactChange.execute(request.challengeId(), request.code()));
	}

	@PostMapping("/sign-out")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void signOut() {
		signOut.execute();
	}

	/** A POST, because it needs a body and some networks drop the body of a DELETE. */
	@PostMapping("/delete")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@RequestBody DeleteAccountRequest request) {
		deleteAccount.execute(request.password(), request.googleIdToken());
	}

}
