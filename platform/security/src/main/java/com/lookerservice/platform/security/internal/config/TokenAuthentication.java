package com.lookerservice.platform.security.internal.config;

import java.util.ArrayList;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import com.lookerservice.platform.security.internal.domain.TokenClaims;
import com.lookerservice.platform.security.models.AccountKind;

/** Gives the request ROLE_USER or ROLE_STAFF, and for staff their permissions. */
@Component
class TokenAuthentication implements Converter<Jwt, AbstractAuthenticationToken> {

	@Override
	public AbstractAuthenticationToken convert(Jwt token) {
		var kind = TokenClaims.account(token).kind();
		var authorities = new ArrayList<GrantedAuthority>();
		authorities.add(new SimpleGrantedAuthority("ROLE_" + kind));
		if (kind == AccountKind.STAFF) {
			TokenClaims.permissions(token).stream().map(SimpleGrantedAuthority::new).forEach(authorities::add);
		}
		return new JwtAuthenticationToken(token, authorities);
	}

}
