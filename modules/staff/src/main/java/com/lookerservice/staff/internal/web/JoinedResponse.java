package com.lookerservice.staff.internal.web;

import java.util.List;

/** The recovery codes are shown only now. Ask the person to keep them somewhere safe. */
record JoinedResponse(StaffTokensResponse tokens, List<String> recoveryCodes) {
}
