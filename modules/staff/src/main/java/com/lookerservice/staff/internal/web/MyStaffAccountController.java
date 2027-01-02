package com.lookerservice.staff.internal.web;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.staff.internal.usecase.account.GetMyAccount;
import com.lookerservice.staff.internal.usecase.account.ReplaceRecoveryCodes;
import com.lookerservice.staff.internal.usecase.password.ChangePassword;
import com.lookerservice.staff.internal.usecase.signin.SignOut;

/** The signed-in staff member's own account. Needs no permission. */
@RestController
@RequestMapping("/api/admin/me")
class MyStaffAccountController {

	private final GetMyAccount getMyAccount;
	private final ChangePassword changePassword;
	private final ReplaceRecoveryCodes replaceRecoveryCodes;
	private final SignOut signOut;

	MyStaffAccountController(GetMyAccount getMyAccount, ChangePassword changePassword,
			ReplaceRecoveryCodes replaceRecoveryCodes, SignOut signOut) {
		this.getMyAccount = getMyAccount;
		this.changePassword = changePassword;
		this.replaceRecoveryCodes = replaceRecoveryCodes;
		this.signOut = signOut;
	}

	/** The portal uses the permissions to decide which pages to show. */
	@GetMapping
	MyStaffAccountResponse me() {
		return MyStaffAccountResponse.of(getMyAccount.execute());
	}

	@PutMapping("/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void changePassword(@Valid @RequestBody ChangeStaffPasswordRequest request) {
		changePassword.execute(request.currentPassword(), request.newPassword());
	}

	@PostMapping("/recovery-codes")
	RecoveryCodesResponse replaceRecoveryCodes(@Valid @RequestBody ReplaceRecoveryCodesRequest request) {
		return new RecoveryCodesResponse(replaceRecoveryCodes.execute(request.code()).values());
	}

	@PostMapping("/sign-out")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void signOut() {
		signOut.execute();
	}

}
