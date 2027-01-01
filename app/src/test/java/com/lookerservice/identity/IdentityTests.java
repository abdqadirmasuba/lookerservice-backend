package com.lookerservice.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.lookerservice.IntegrationTest;
import com.lookerservice.TestGoogle;
import com.lookerservice.identity.internal.usecase.cleanup.DeleteExpiredRecords;
import com.lookerservice.identity.models.UserDeleted;
import com.lookerservice.identity.models.UserPhoneChanged;

@IntegrationTest
@RecordApplicationEvents
class IdentityTests {

	private static final String PASSWORD = "correct horse";

	/** New for each test, so that attempts from earlier tests are not counted. */
	private final String ip = "test-" + UUID.randomUUID();
	private final String email = "amina." + UUID.randomUUID() + "@example.com";
	private final String phone = "+2567" + "%08d".formatted(Math.floorMod(UUID.randomUUID().hashCode(), 100_000_000));

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	IdentityApi identity;

	@Autowired
	DeleteExpiredRecords deleteExpiredRecords;

	@Autowired
	ApplicationEvents events;

	@Test
	void signsUpWithEmailThenSignsInAndOut() throws Exception {
		var tokens = signUp(email.toUpperCase());
		me(tokens).andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.firstName").value("Amina"))
				.andExpect(jsonPath("$.lastName").isEmpty())
				.andExpect(jsonPath("$.hasPassword").value(true));
		assertThat(jdbc.sql("select count(*) from identity.consent c join identity.\"user\" u on u.id = c.user_id where u.email = ?")
				.param(email).query(Integer.class).single()).isEqualTo(2);
		assertThat(identity.findUserByEmail(email).orElseThrow().hasFullName()).isFalse();

		var second = signIn(email, PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		send(post("/api/me/sign-out"), "{}", second).andExpect(status().isNoContent());
		refresh(JsonPath.read(second, "$.refreshToken")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("session_ended"));
		refresh(JsonPath.read(tokens, "$.refreshToken")).andExpect(status().isOk());
	}

	@Test
	void aPhoneNumberGetsItsCodeOnWhatsapp() throws Exception {
		var local = "0" + phone.substring(4, 7) + " " + phone.substring(7);
		signUp(local);
		assertThat(jdbc.sql("select channel from notifications.message where destination = ?").param(phone)
				.query(String.class).list()).containsExactly("WHATSAPP");
		assertThat(identity.findUserByPhone(local)).isPresent();
		signIn(phone, PASSWORD).andExpect(status().isOk());
		signIn(phone, "wrong password").andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("sign_in_failed"));
	}

	@Test
	void aWrongCodeStopsWorkingAfterFiveTries() throws Exception {
		var challenge = startSignUp(email);
		var code = lastCode(email);
		var wrong = code.equals("000000") ? "111111" : "000000";
		for (int i = 0; i < 5; i++) {
			confirm(challenge, wrong).andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("code_invalid"));
		}
		confirm(challenge, code).andExpect(status().isUnprocessableContent());
		signIn(email, PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void aCodeWorksOnceAndNotAfterItExpires() throws Exception {
		var used = startSignUp(email);
		var code = lastCode(email);
		confirm(used, code).andExpect(status().isOk());
		confirm(used, code).andExpect(status().isUnprocessableContent());

		var late = startSignUp(phone);
		jdbc.sql("update identity.otp_challenge set expires_at = now() - interval '1 second' where id = ?")
				.param(UUID.fromString(late)).update();
		confirm(late, lastCode(phone)).andExpect(status().isUnprocessableContent());
	}

	@Test
	void signUpDoesNotShowWhoHasAnAccount() throws Exception {
		signUp(email);
		var challenge = startSignUp(email);
		assertThat(challenge).isNotBlank();
		assertThat(jdbc.sql("select template from notifications.message where destination = ? order by template")
				.param(email).query(String.class).list()).containsExactly("account_exists", "verification_code");
		send(post("/api/public/identity/password-reset"), "{\"contact\":\"nobody-" + email + "\"}", null)
				.andExpect(status().isOk()).andExpect(jsonPath("$.challengeId").exists());
	}

	@Test
	void signUpNeedsConsentAndAGoodPassword() throws Exception {
		send(post("/api/public/identity/sign-up"), signUpBody(email, PASSWORD).replace("\"acceptedDataAbroad\":true", "\"acceptedDataAbroad\":false"), null)
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("acceptedDataAbroad"));
		send(post("/api/public/identity/sign-up"), signUpBody(email, PASSWORD).replace(",\"acceptedTerms\":true", ""), null)
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("acceptedTerms"));
		send(post("/api/public/identity/sign-up"), signUpBody(email, "short"), null)
				.andExpect(jsonPath("$.code").value("password_too_short"));
		send(post("/api/public/identity/sign-up"), signUpBody("not a contact", PASSWORD), null)
				.andExpect(jsonPath("$.code").value("contact_invalid"));
	}

	@Test
	void guessingPasswordsIsStopped() throws Exception {
		for (int i = 0; i < 10; i++) {
			signIn(email, "guess " + i).andExpect(status().isUnauthorized());
		}
		signIn(email, "guess").andExpect(status().isTooManyRequests());
	}

	@Test
	void aRefreshTokenCanBeRetriedQuicklyButNotReplayedLater() throws Exception {
		String first = JsonPath.read(signUp(email), "$.refreshToken");
		refresh(first).andExpect(status().isOk());
		var newest = refresh(first).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

		jdbc.sql("update identity.session set refreshed_at = now() - interval '5 minutes'").update();
		refresh(first).andExpect(status().isUnauthorized());
		refresh(JsonPath.read(newest, "$.refreshToken")).andExpect(status().isUnauthorized());
	}

	@Test
	void googleWorksForWebAndMobileWithOneAccount() throws Exception {
		var googleId = UUID.randomUUID().toString();
		google(TestGoogle.idToken(TestGoogle.WEB, googleId, email, Map.of()), false)
				.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("consent_required"));

		send(post("/api/public/identity/google"), "{\"idToken\":\""
				+ TestGoogle.idToken(TestGoogle.WEB, googleId, email, Map.of()) + "\"}", null)
				.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("consent_required"));

		var web = google(TestGoogle.idToken(TestGoogle.WEB, googleId, email, Map.of()), true)
				.andExpect(status().isOk()).andExpect(jsonPath("$.newAccount").value(true))
				.andReturn().getResponse().getContentAsString();
		var user = identity.findUserByEmail(email).orElseThrow();
		assertThat(user.hasFullName()).isTrue();
		for (var app : List.of(TestGoogle.ANDROID, TestGoogle.IOS)) {
			google(TestGoogle.idToken(app, googleId, email, Map.of("iss", "accounts.google.com")), false)
					.andExpect(status().isOk()).andExpect(jsonPath("$.newAccount").value(false));
		}
		assertThat(jdbc.sql("select count(*) from identity.session where user_id = ?").param(user.id())
				.query(Integer.class).single()).isEqualTo(3);
		String token = JsonPath.read(web, "$.tokens.accessToken");
		mvc.perform(get("/api/me").header("Authorization", "Bearer " + token)).andExpect(jsonPath("$.hasGoogle").value(true))
				.andExpect(jsonPath("$.hasPassword").value(false));
	}

	@Test
	void googleJoinsAnAccountWithTheSameEmail() throws Exception {
		signUp(email);
		google(TestGoogle.idToken(TestGoogle.ANDROID, UUID.randomUUID().toString(), email, Map.of()), false)
				.andExpect(status().isOk()).andExpect(jsonPath("$.newAccount").value(false));
		signIn(email, PASSWORD).andExpect(status().isOk());
	}

	@Test
	void googleTokensForOthersAreRefused() throws Exception {
		var bad = List.of(
				TestGoogle.idToken("another-app.apps.googleusercontent.com", "1", email, Map.of()),
				TestGoogle.idToken(TestGoogle.WEB, "1", email, Map.of("iss", "https://evil.example")),
				TestGoogle.idToken(TestGoogle.WEB, "1", email, Map.of("email_verified", false)),
				TestGoogle.idToken(TestGoogle.WEB, "1", email, Map.of("exp", new Date(System.currentTimeMillis() - 600_000))),
				"nonsense");
		for (var token : bad) {
			google(token, true).andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.code").value("google_sign_in_failed"));
		}
		assertThat(identity.findUserByEmail(email)).isEmpty();
	}

	@Test
	void resettingThePasswordSignsOutEverywhere() throws Exception {
		String old = JsonPath.read(signUp(email), "$.refreshToken");
		var response = send(post("/api/public/identity/password-reset"), "{\"contact\":\"" + email + "\"}", null)
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		send(post("/api/public/identity/password-reset/confirm"), """
				{"challengeId":"%s","code":"%s","newPassword":"another horse"}"""
				.formatted(JsonPath.<String>read(response, "$.challengeId"), lastCode(email)), null).andExpect(status().isNoContent());
		refresh(old).andExpect(status().isUnauthorized());
		signIn(email, PASSWORD).andExpect(status().isUnauthorized());
		signIn(email, "another horse").andExpect(status().isOk());
	}

	@Test
	void changesNamePasswordAndPhone() throws Exception {
		var tokens = signUp(email);
		send(put("/api/me/name"), "{\"firstName\":\" Amina \",\"lastName\":\"Nakato\"}", tokens).andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Amina")).andExpect(jsonPath("$.lastName").value("Nakato"));

		send(put("/api/me/password"), "{\"currentPassword\":\"wrong one\",\"newPassword\":\"another horse\"}", tokens)
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("not_confirmed"));
		send(put("/api/me/password"), "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"another horse\"}", tokens)
				.andExpect(status().isNoContent());
		refresh(JsonPath.read(tokens, "$.refreshToken")).andExpect(status().isOk());

		send(post("/api/me/contact"), "{\"contact\":\"" + phone + "\"}", tokens).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("not_confirmed"));
		var response = send(post("/api/me/contact"),
				"{\"contact\":\"" + phone + "\",\"password\":\"another horse\"}", tokens).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		send(post("/api/me/contact/confirm"), confirmBody(JsonPath.read(response, "$.challengeId"), lastCode(phone)), tokens)
				.andExpect(status().isOk()).andExpect(jsonPath("$.phone").value(phone)).andExpect(jsonPath("$.email").value(email));
		assertThat(events.stream(UserPhoneChanged.class)).hasSize(1);
		signIn(phone, "another horse").andExpect(status().isOk());
	}

	@Test
	void deletingTheAccountErasesThePerson() throws Exception {
		var tokens = signUp(email);
		var userId = identity.findUserByEmail(email).orElseThrow().id();
		send(post("/api/me/delete"), "{}", tokens).andExpect(status().isForbidden());
		send(post("/api/me/delete"), "{\"password\":\"" + PASSWORD + "\"}", tokens).andExpect(status().isNoContent());

		assertThat(events.stream(UserDeleted.class)).containsExactly(new UserDeleted(userId));
		assertThat(identity.findUser(userId)).isEmpty();
		me(tokens).andExpect(status().isNotFound());
		refresh(JsonPath.read(tokens, "$.refreshToken")).andExpect(status().isUnauthorized());
		assertThat(jdbc.sql("select count(*) from identity.\"user\" where id = ? and email is null and first_name = 'Deleted'")
				.param(userId).query(Integer.class).single()).isEqualTo(1);
		signUp(email);
	}

	@Test
	void unfinishedSignUpsAreCleanedUp() throws Exception {
		var challenge = UUID.fromString(startSignUp(email));
		jdbc.sql("update identity.otp_challenge set expires_at = now() - interval '2 days' where id = ?").param(challenge).update();
		deleteExpiredRecords.execute();
		assertThat(jdbc.sql("select count(*) from identity.sign_up where challenge_id = ?").param(challenge)
				.query(Integer.class).single()).isZero();
	}

	private String signUp(String contact) throws Exception {
		var challenge = startSignUp(contact);
		return confirm(challenge, lastCode(contact.contains("@") ? email : phone)).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
	}

	private String startSignUp(String contact) throws Exception {
		var response = send(post("/api/public/identity/sign-up"), signUpBody(contact, PASSWORD), null)
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.challengeId");
	}

	private static String signUpBody(String contact, String password) {
		return """
				{"contact":"%s","password":"%s","firstName":"Amina","acceptedTerms":true,"acceptedDataAbroad":true}"""
				.formatted(contact, password);
	}

	private ResultActions confirm(String challengeId, String code) throws Exception {
		return send(post("/api/public/identity/sign-up/confirm"), confirmBody(challengeId, code), null);
	}

	private static String confirmBody(String challengeId, String code) {
		return "{\"challengeId\":\"" + challengeId + "\",\"code\":\"" + code + "\",\"device\":\"Test phone\"}";
	}

	private ResultActions signIn(String contact, String password) throws Exception {
		return send(post("/api/public/identity/sign-in"), "{\"contact\":\"" + contact + "\",\"password\":\"" + password + "\"}", null);
	}

	private ResultActions google(String idToken, boolean consent) throws Exception {
		return send(post("/api/public/identity/google"), """
				{"idToken":"%s","acceptedTerms":%s,"acceptedDataAbroad":%s}""".formatted(idToken, consent, consent), null);
	}

	private ResultActions refresh(String refreshToken) throws Exception {
		return send(post("/api/public/identity/refresh"), "{\"refreshToken\":\"" + refreshToken + "\"}", null);
	}

	private ResultActions me(String tokens) throws Exception {
		return send(get("/api/me"), "{}", tokens);
	}

	/** @param tokens the response of a sign-in, or null for a visitor */
	private ResultActions send(MockHttpServletRequestBuilder request, String body, String tokens) throws Exception {
		if (tokens != null) {
			request.header("Authorization", "Bearer " + JsonPath.<String>read(tokens, "$.accessToken"));
		}
		return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body).with(http -> {
			http.setRemoteAddr(ip);
			return http;
		}));
	}

	/** Reads the newest code from the waiting message, as the person would on their phone. */
	private String lastCode(String destination) {
		var bodies = jdbc.sql("""
				select substring(body from '^\\d{6}') from notifications.message
				where destination = ? and template = 'verification_code' and id not in (select unnest(?::uuid[]))""")
				.param(destination).param(seen.toArray(UUID[]::new)).query(String.class).list();
		seen.addAll(jdbc.sql("select id from notifications.message where destination = ?").param(destination).query(UUID.class).list());
		return bodies.getLast();
	}

	private final Set<UUID> seen = new HashSet<>();

}
