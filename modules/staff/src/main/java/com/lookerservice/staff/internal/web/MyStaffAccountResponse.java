package com.lookerservice.staff.internal.web;

import java.util.Set;
import java.util.UUID;

import com.lookerservice.staff.internal.domain.MyStaffAccount;

record MyStaffAccountResponse(UUID id, String name, String email, Set<String> permissions, int recoveryCodesLeft) {

	static MyStaffAccountResponse of(MyStaffAccount me) {
		return new MyStaffAccountResponse(me.staff().id(), me.staff().name(), me.staff().email(), me.permissions(),
				me.recoveryCodesLeft());
	}

}
