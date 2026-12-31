package com.lookerservice.platform.security.internal.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.platform.security.internal.domain.TokenClaims;
import com.lookerservice.platform.security.internal.usecase.IssueAccessToken;
import com.lookerservice.platform.security.models.Account;
import com.lookerservice.platform.security.models.AccountKind;

/** Checks who can reach which path, and the error format. Needs no database. */
@SpringBootTest(properties = "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@AutoConfigureMockMvc
@Import(SecurityTests.ProbeController.class)
class SecurityTests {

	private static final UUID ACCOUNT = UUID.randomUUID();
	private static final UUID SESSION = UUID.randomUUID();

	@Autowired
	MockMvc mvc;

	@Autowired
	SecurityApi security;

	@Autowired
	JwtEncoder encoder;

	@Test
	void visitorsReachOnlyPublicPaths() throws Exception {
		mvc.perform(get("/api/public/who")).andExpect(status().isOk()).andExpect(content().string("visitor"));
		for (var path : new String[] { "/api/who", "/api/admin/who", "/elsewhere" }) {
			mvc.perform(get(path)).andExpect(status().isUnauthorized())
					.andExpect(header().string("WWW-Authenticate", "Bearer"))
					.andExpect(jsonPath("$.code").value("not_signed_in"));
		}
	}

	@Test
	void usersAreRecognisedButNeverReachAdmin() throws Exception {
		var token = security.tokenForUser(ACCOUNT, SESSION).value();
		for (var path : new String[] { "/api/who", "/api/public/who" }) {
			mvc.perform(get(path).header("Authorization", "Bearer " + token)).andExpect(status().isOk())
					.andExpect(content().string("USER " + ACCOUNT + " " + SESSION));
		}
		mvc.perform(get("/api/admin/who").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("not_allowed"));
	}

	@Test
	void staffNeedThePermissionAndCannotActAsUsers() throws Exception {
		var allowed = security.tokenForStaff(ACCOUNT, SESSION, Set.of("probe.read")).value();
		var other = security.tokenForStaff(ACCOUNT, SESSION, Set.of("something.else")).value();
		mvc.perform(get("/api/admin/who").header("Authorization", "Bearer " + allowed)).andExpect(status().isOk());
		mvc.perform(get("/api/admin/who").header("Authorization", "Bearer " + other)).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("not_allowed"));
		mvc.perform(get("/api/who").header("Authorization", "Bearer " + allowed)).andExpect(status().isForbidden());
	}

	@Test
	void expiredAndForgedTokensAreRefused() throws Exception {
		var account = new Account(AccountKind.USER, ACCOUNT, SESSION);
		var expiredClaims = TokenClaims.write(account, Set.of(), Instant.now().minusSeconds(3600), Instant.now().minusSeconds(1800));
		var expired = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expiredClaims))
				.getTokenValue();
		var otherKey = new TokenConfiguration().tokenKey(new SecurityProperties("", Duration.ofMinutes(15)));
		var forged = new IssueAccessToken(new TokenConfiguration().jwtEncoder(otherKey),
				new SecurityProperties("", Duration.ofMinutes(15))).execute(account, Set.of()).value();
		for (var token : new String[] { expired, forged, "nonsense" }) {
			mvc.perform(get("/api/who").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.code").value("not_signed_in"));
		}
	}

	@Test
	void shortSecretsAreRefused() {
		assertThatThrownBy(() -> new TokenConfiguration().tokenKey(new SecurityProperties("short", Duration.ofMinutes(15))))
				.hasMessageContaining("at least 32 characters");
	}

	@Test
	void errorsShareOneFormat() throws Exception {
		mvc.perform(get("/api/public/missing")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("probe_not_found"))
				.andExpect(jsonPath("$.detail").value("No such probe."));
		mvc.perform(get("/api/public/no-such-path")).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("not_found"));
		mvc.perform(post("/api/public/names").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("validation_failed"))
				.andExpect(jsonPath("$.fields[0].field").value("name"));
		mvc.perform(post("/api/public/names").contentType(MediaType.APPLICATION_JSON).content("{oops"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("bad_request"));
		mvc.perform(get("/api/public/broken")).andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("internal_error"))
				.andExpect(content().string(not(containsString("secret detail"))));
	}

	@SpringBootApplication(scanBasePackages = "com.lookerservice.platform")
	static class TestApplication {
	}

	@RestController
	static class ProbeController {

		record Name(@NotBlank String name) {
		}

		private final SecurityApi security;

		ProbeController(SecurityApi security) {
			this.security = security;
		}

		@GetMapping({ "/api/public/who", "/api/who" })
		String who() {
			return security.currentAccount().map(a -> a.kind() + " " + a.id() + " " + a.sessionId()).orElse("visitor");
		}

		@GetMapping("/api/admin/who")
		@PreAuthorize("hasAuthority('probe.read')")
		String admin() {
			return security.requireAccount().kind().name();
		}

		@GetMapping("/api/public/missing")
		void missing() {
			throw ApiException.notFound("probe_not_found", "No such probe.");
		}

		@GetMapping("/api/public/broken")
		void broken() {
			throw new IllegalStateException("secret detail");
		}

		@PostMapping("/api/public/names")
		void names(@Valid @RequestBody Name name) {
		}

	}

}
