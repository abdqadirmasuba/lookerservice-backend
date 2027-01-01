package com.lookerservice.identity.internal.web;

/** For a new account, show the name from Google so the user can check it. */
record GoogleResponse(TokensResponse tokens, boolean newAccount) {
}
