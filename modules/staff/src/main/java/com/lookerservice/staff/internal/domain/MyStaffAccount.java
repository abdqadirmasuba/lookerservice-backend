package com.lookerservice.staff.internal.domain;

import java.util.Set;

public record MyStaffAccount(StaffUser staff, Set<String> permissions, int recoveryCodesLeft) {
}
