package com.lookerservice.staff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minidev.json.JSONObject;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.jayway.jsonpath.JsonPath;
import com.lookerservice.IntegrationTest;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.platform.security.models.Permission;
import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.config.StaffProperties;
import com.lookerservice.staff.internal.domain.DeclaredPermissions;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.SecondFactorSecret;
import com.lookerservice.staff.internal.persistence.EmailLinkRepository;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.invitation.InviteFirstStaff;
import com.lookerservice.staff.internal.usecase.link.SendLink;

@IntegrationTest
class StaffTests {

	private static final String PASSWORD = "correct horse battery";

	/** New for each test, so that attempts from earlier tests are not counted. */
	private final String ip = "test-" + UUID.randomUUID();
	private final String email = "okello." + UUID.randomUUID() + "@example.com";
	/** The authenticator app of each person, by email. */
	private final Map<String, SecondFactorSecret> phones = new HashMap<>();

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	StaffApi staff;

	@Autowired
	SecurityApi security;

	@Autowired
	DeclaredPermissions declared;

	@Autowired
	RequestMappingHandlerMapping requestMappingHandlerMapping;

	@Autowired
	StaffRepository staffRepository;

	@Autowired
	EmailLinkRepository links;

	@Autowired
	RoleRepository roles;

	@Autowired
	SendLink sendLink;

	@Autowired
	AuditApi audit;

	@Test
	void theFirstSuperAdminIsInvitedOnlyWhileThereIsNobody() throws Exception {
		jdbc.sql("delete from staff.staff_user").update();
		var properties = new StaffProperties(Duration.ofHours(12), "", "https://admin.example", email.toUpperCase());
		var invite = new InviteFirstStaff(properties, staffRepository, links, roles, sendLink, audit);
		invite.execute();
		invite.execute();
		assertThat(messages(email)).hasSize(1);

		// The invitation expired, so the next start sends another one.
		jdbc.sql("update staff.email_link set expires_at = now() - interval '1 second'").update();
		invite.execute();
		assertThat(messages(email)).hasSize(2);

		var tokens = join(email);
		send(get("/api/admin/me"), "{}", tokens).andExpect(status().isOk())
				.andExpect(jsonPath("$.permissions.length()").value(declared.all().size()));
		jdbc.sql("delete from staff.email_link").update();
		invite.execute();
		assertThat(messages(email)).hasSize(2);
	}

	@Test
	void signsInWithPasswordAndSecondFactor() throws Exception {
		member(email, "Super admin");
		signIn(email, "wrong password").andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("sign_in_failed"));
		signIn("nobody-" + email, PASSWORD).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("sign_in_failed"));

		String id = JsonPath.read(body(signIn(email.toUpperCase(), PASSWORD).andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").doesNotExist())), "$.signInId");
		confirm(id, "000 00").andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("code_invalid"));
		var code = code(email);
		var tokens = body(confirm(id, code).andExpect(status().isOk()));
		send(get("/api/admin/me"), "{}", tokens).andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.recoveryCodesLeft").value(8));
		send(get("/api/me"), "{}", tokens).andExpect(status().isForbidden());

		confirm(id, code(email)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("sign_in_expired"));
		send(post("/api/admin/me/sign-out"), "{}", tokens).andExpect(status().isNoContent());
		refresh(tokens).andExpect(status().isUnauthorized());
	}

	@Test
	void aSecondFactorCodeWorksOnce() throws Exception {
		member(email, "Super admin");
		var code = code(email);
		confirm(startSignIn(email), code).andExpect(status().isOk());
		confirm(startSignIn(email), code).andExpect(status().isUnprocessableContent());
	}

	@Test
	void guessingTheSecondFactorIsStopped() throws Exception {
		member(email, "Super admin");
		var id = startSignIn(email);
		// Accepting the invitation used the first of the 10 tries.
		for (int i = 0; i < 9; i++) {
			confirm(id, "guess").andExpect(status().isUnprocessableContent());
		}
		confirm(id, code(email)).andExpect(status().isTooManyRequests());
	}

	@Test
	void aRecoveryCodeWorksOnceAndCanBeReplaced() throws Exception {
		invite(email, "Super admin");
		var joined = accept(email);
		List<String> codes = JsonPath.read(joined, "$.recoveryCodes");
		assertThat(codes).hasSize(8).doesNotHaveDuplicates();
		confirm(startSignIn(email), codes.getFirst().toLowerCase()).andExpect(status().isOk());
		confirm(startSignIn(email), codes.getFirst()).andExpect(status().isUnprocessableContent());

		var tokens = tokens(joined);
		send(post("/api/admin/me/recovery-codes"), "{\"code\":\"" + code(email) + "\"}", tokens).andExpect(status().isOk())
				.andExpect(jsonPath("$.recoveryCodes.length()").value(8));
		confirm(startSignIn(email), codes.get(1)).andExpect(status().isUnprocessableContent());
	}

	@Test
	void invitationsNeedAGoodPasswordAndWorkOnce() throws Exception {
		invite(email, "Reviewer");
		var token = linkToken(email);
		var setup = body(send(post("/api/public/staff/invitation"), "{\"token\":\"" + token + "\"}", null).andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email)));
		assertThat(JsonPath.<String>read(setup, "$.uri")).startsWith("otpauth://totp/LookerService:").contains("secret=");
		phones.put(email, new SecondFactorSecret(JsonPath.read(setup, "$.secret")));
		assertThat(jdbc.sql("select second_factor_secret from staff.staff_user where email = ?").param(email)
				.query(String.class).single()).doesNotContain(phones.get(email).value());

		acceptWith(token, "too short", code(email)).andExpect(jsonPath("$.code").value("password_too_short"));
		acceptWith(token, PASSWORD, "wrong").andExpect(jsonPath("$.code").value("code_invalid"));
		signIn(email, PASSWORD).andExpect(status().isUnauthorized());
		acceptWith(token, PASSWORD, code(email)).andExpect(status().isOk());
		acceptWith(token, PASSWORD, code(email)).andExpect(jsonPath("$.code").value("link_invalid"));
	}

	@Test
	void resettingThePasswordNeedsTheSecondFactor() throws Exception {
		var old = member(email, "Super admin");
		send(post("/api/public/staff/password-reset"), "{\"email\":\"nobody-" + email + "\"}", null).andExpect(status().isNoContent());
		assertThat(messages("nobody-" + email)).isEmpty();
		send(post("/api/public/staff/password-reset"), "{\"email\":\"" + email + "\"}", null).andExpect(status().isNoContent());
		var token = linkToken(email);
		resetPassword(token, "wrong").andExpect(jsonPath("$.code").value("code_invalid"));
		acceptWith(token, PASSWORD, code(email)).andExpect(jsonPath("$.code").value("link_invalid"));
		resetPassword(token, code(email)).andExpect(status().isNoContent());
		refresh(old).andExpect(status().isUnauthorized());
		signIn(email, PASSWORD).andExpect(status().isUnauthorized());
		signIn(email, "another long password").andExpect(status().isOk());
	}

	@Test
	void changingThePasswordSignsOutOtherBrowsers() throws Exception {
		var other = member(email, "Super admin");
		var mine = body(confirm(startSignIn(email), code(email)).andExpect(status().isOk()));
		var change = "{\"currentPassword\":\"%s\",\"newPassword\":\"another long password\"}";
		send(put("/api/admin/me/password"), change.formatted("wrong"), mine).andExpect(status().isForbidden());
		send(put("/api/admin/me/password"), change.formatted(PASSWORD), mine).andExpect(status().isNoContent());
		refresh(other).andExpect(status().isUnauthorized());
		refresh(mine).andExpect(status().isOk());
	}

	@Test
	void sessionsEndAtAFixedTimeAndStopAReplayedToken() throws Exception {
		var tokens = member(email, "Super admin");
		var next = body(refresh(tokens).andExpect(status().isOk()));
		assertThat(OffsetDateTime.parse(JsonPath.<String>read(next, "$.refreshTokenExpiresAt")).toInstant())
				.isCloseTo(OffsetDateTime.parse(JsonPath.<String>read(tokens, "$.refreshTokenExpiresAt")).toInstant(),
						within(1, ChronoUnit.MILLIS));
		jdbc.sql("update staff.session set refreshed_at = now() - interval '5 minutes'").update();
		refresh(tokens).andExpect(status().isUnauthorized());
		refresh(next).andExpect(status().isUnauthorized());
	}

	@Test
	void rolesDecideWhatStaffMayDo() throws Exception {
		var admin = member(email, "Super admin");
		var name = "Auditor " + UUID.randomUUID();
		String role = JsonPath.read(body(send(post("/api/admin/roles"), roleBody(name, "audit.read"), admin)
				.andExpect(status().isCreated())), "$.id");
		send(post("/api/admin/roles"), roleBody(name.toUpperCase()), admin).andExpect(status().isConflict());
		send(post("/api/admin/roles"), roleBody("Other", "no.such"), admin).andExpect(jsonPath("$.code").value("permission_not_found"));

		var person = "auditor-" + email;
		var tokens = member(person, name);
		var id = idOf(person);
		send(get("/api/admin/audit"), "{}", tokens).andExpect(status().isOk());
		send(get("/api/admin/settings"), "{}", tokens).andExpect(status().isForbidden());
		assertThat(staff.hasPermission(id, "audit.read")).isTrue();
		assertThat(staff.hasPermission(id, "settings.read")).isFalse();

		send(delete("/api/admin/roles/" + role), "{}", admin).andExpect(jsonPath("$.code").value("role_in_use"));
		send(put("/api/admin/roles/" + role), roleBody(name, "settings.read"), admin).andExpect(status().isOk());
		var refreshed = body(refresh(tokens).andExpect(status().isOk()));
		send(get("/api/admin/settings"), "{}", refreshed).andExpect(status().isOk());
		send(get("/api/admin/audit"), "{}", refreshed).andExpect(status().isForbidden());

		send(put("/api/admin/staff/" + id + "/roles"), "{\"roleIds\":[\"" + roleId("Reviewer") + "\"]}", admin)
				.andExpect(status().isOk()).andExpect(jsonPath("$.roles[0].name").value("Reviewer"));
		send(delete("/api/admin/roles/" + role), "{}", admin).andExpect(status().isNoContent());
		send(put("/api/admin/roles/" + roleId("Super admin")), roleBody("Mine"), admin).andExpect(jsonPath("$.code").value("role_fixed"));
	}

	@Test
	void nobodyCanGiveMoreThanTheyHave() throws Exception {
		var admin = member(email, "Super admin");
		var name = "Manager " + UUID.randomUUID();
		send(post("/api/admin/roles"), roleBody(name, "staff.read", "staff.write", "roles.write"), admin).andExpect(status().isCreated());
		var managerEmail = "manager-" + email;
		var manager = member(managerEmail, name);

		send(post("/api/admin/staff"), inviteBody("friend-" + email, "Super admin"), manager)
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("not_enough_permission"));
		send(post("/api/admin/roles"), roleBody("Sneaky", "settings.write"), manager).andExpect(jsonPath("$.code").value("not_enough_permission"));
		for (var action : List.of("suspend", "reset-access")) {
			send(post("/api/admin/staff/" + idOf(email) + "/" + action), "{}", manager)
					.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("not_enough_permission"));
		}
		send(put("/api/admin/staff/" + idOf(managerEmail) + "/roles"), "{\"roleIds\":[\"" + roleId("Reviewer") + "\"]}", manager)
				.andExpect(jsonPath("$.code").value("own_account"));
		send(post("/api/admin/staff/" + idOf(email) + "/suspend"), "{}", admin).andExpect(jsonPath("$.code").value("own_account"));
		send(post("/api/admin/staff"), inviteBody("friend-" + email, "Reviewer"), manager).andExpect(status().isCreated());
	}

	@Test
	void suspendedStaffAreOutUntilRestored() throws Exception {
		var admin = member(email, "Super admin");
		var person = "second-" + email;
		var tokens = member(person, "Super admin");
		var path = "/api/admin/staff/" + idOf(person);
		send(post(path + "/suspend"), "{}", admin).andExpect(status().isNoContent());
		refresh(tokens).andExpect(status().isUnauthorized());
		signIn(person, PASSWORD).andExpect(status().isUnauthorized());
		// The access token still works for some minutes, but it cannot be used to change staff.
		send(post("/api/admin/staff/" + idOf(email) + "/suspend"), "{}", tokens).andExpect(jsonPath("$.code").value("not_enough_permission"));
		assertThat(staff.hasPermission(idOf(person), "audit.read")).isFalse();
		assertThat(staff.findStaff(idOf(person))).isPresent();

		send(post(path + "/restore"), "{}", admin).andExpect(status().isNoContent());
		confirm(startSignIn(person), code(person)).andExpect(status().isOk());
		send(get("/api/admin/staff"), "{}", admin).andExpect(jsonPath("$[?(@.email == '" + person + "')].status").value("ACTIVE"));
	}

	@Test
	void resettingAccessMeansJoiningAgain() throws Exception {
		var admin = member(email, "Super admin");
		var person = "lost-phone-" + email;
		var tokens = member(person, "Reviewer");
		send(post("/api/admin/staff/" + idOf(person) + "/reset-access"), "{}", admin).andExpect(status().isNoContent());
		refresh(tokens).andExpect(status().isUnauthorized());
		signIn(person, PASSWORD).andExpect(status().isUnauthorized());
		join(person);
		confirm(startSignIn(person), code(person)).andExpect(status().isOk());
	}

	@Test
	void usersNeverReachTheAdminPortal() throws Exception {
		var user = security.tokenForUser(UUID.randomUUID(), UUID.randomUUID()).value();
		mvc.perform(get("/api/admin/me").header("Authorization", "Bearer " + user)).andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/staff")).andExpect(status().isUnauthorized());
	}

	/** Without this, a mistyped code would lock everyone out of an endpoint, and a missing one would let all staff in. */
	@Test
	void everyAdminEndpointUsesADeclaredPermission() {
		var codes = declared.all().stream().map(Permission::code).toList();
		assertThat(codes).doesNotHaveDuplicates();
		requestMappingHandlerMapping.getHandlerMethods().forEach((mapping, method) -> {
			var admin = mapping.getPatternValues().stream()
					.anyMatch(path -> path.startsWith("/api/admin/") && !path.startsWith("/api/admin/me"));
			if (admin) {
				var rule = method.getMethodAnnotation(PreAuthorize.class);
				assertThat(rule).as("@PreAuthorize on " + method).isNotNull();
				var used = Pattern.compile("'([^']+)'").matcher(rule.value()).results().map(code -> code.group(1)).toList();
				assertThat(used).as(method.toString()).isNotEmpty().isSubsetOf(codes);
			}
		});
	}

	/** Creates an active staff member and returns their tokens. */
	private String member(String address, String role) throws Exception {
		invite(address, role);
		return join(address);
	}

	private void invite(String address, String role) {
		var invited = staffRepository.add(address, "Okello");
		roles.give(invited.id(), roles.find(List.of(roleId(role))));
		sendLink.execute(invited, LinkPurpose.INVITATION);
	}

	private String join(String address) throws Exception {
		return tokens(accept(address));
	}

	/** Opens the invitation from the email, and sets up the authenticator app and password. */
	private String accept(String address) throws Exception {
		var token = linkToken(address);
		var setup = body(send(post("/api/public/staff/invitation"), "{\"token\":\"" + token + "\"}", null).andExpect(status().isOk()));
		phones.put(address, new SecondFactorSecret(JsonPath.read(setup, "$.secret")));
		return body(acceptWith(token, PASSWORD, code(address)).andExpect(status().isOk()));
	}

	private static String tokens(String joined) {
		return new JSONObject(JsonPath.<Map<String, Object>>read(joined, "$.tokens")).toString();
	}

	private ResultActions acceptWith(String token, String password, String code) throws Exception {
		return send(post("/api/public/staff/invitation/accept"),
				"{\"token\":\"%s\",\"password\":\"%s\",\"code\":\"%s\"}".formatted(token, password, code), null);
	}

	private ResultActions resetPassword(String token, String code) throws Exception {
		return send(post("/api/public/staff/password-reset/confirm"),
				"{\"token\":\"%s\",\"newPassword\":\"another long password\",\"code\":\"%s\"}".formatted(token, code), null);
	}

	private ResultActions signIn(String address, String password) throws Exception {
		return send(post("/api/public/staff/sign-in"), "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(address, password), null);
	}

	private String startSignIn(String address) throws Exception {
		return JsonPath.read(body(signIn(address, PASSWORD).andExpect(status().isOk())), "$.signInId");
	}

	private ResultActions confirm(String signInId, String code) throws Exception {
		return send(post("/api/public/staff/sign-in/confirm"), "{\"signInId\":\"%s\",\"code\":\"%s\"}".formatted(signInId, code), null);
	}

	private ResultActions refresh(String tokens) throws Exception {
		return send(post("/api/public/staff/refresh"),
				"{\"refreshToken\":\"" + JsonPath.<String>read(tokens, "$.refreshToken") + "\"}", null);
	}

	/** What the phone shows now. Forgets the last code used, because a test cannot wait 30 seconds for the next. */
	private String code(String address) {
		jdbc.sql("update staff.staff_user set last_code_step = null where email = ?").param(address).update();
		return phones.get(address).codeAt(SecondFactorSecret.stepAt(Instant.now()));
	}

	private String linkToken(String address) {
		return messages(address).stream().map(text -> text.replaceAll("(?s).*#token=([\\w-]+).*", "$1"))
				.filter(token -> links.lock(new SecretToken(token), LinkPurpose.INVITATION).isPresent()
						|| links.lock(new SecretToken(token), LinkPurpose.RESET_PASSWORD).isPresent())
				.findFirst().orElseThrow();
	}

	private List<String> messages(String address) {
		return jdbc.sql("select body from notifications.message where destination = ?").param(address).query(String.class).list();
	}

	private UUID idOf(String address) {
		return jdbc.sql("select id from staff.staff_user where email = ?").param(address).query(UUID.class).single();
	}

	private UUID roleId(String name) {
		return roles.findIdByName(name).orElseThrow();
	}

	private String inviteBody(String address, String role) {
		return "{\"email\":\"%s\",\"name\":\"Friend\",\"roleIds\":[\"%s\"]}".formatted(address, roleId(role));
	}

	private static String roleBody(String name, String... permissions) {
		var codes = Stream.of(permissions).map(code -> "\"" + code + "\"").collect(Collectors.joining(","));
		return "{\"name\":\"%s\",\"permissions\":[%s]}".formatted(name, codes);
	}

	private static String body(ResultActions result) throws Exception {
		return result.andReturn().getResponse().getContentAsString();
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

}
