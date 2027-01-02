package com.lookerservice.staff.internal.domain;

import java.util.List;

public record StaffWithRoles(StaffUser staff, List<Role> roles) {
}
