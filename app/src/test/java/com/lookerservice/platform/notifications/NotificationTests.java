package com.lookerservice.platform.notifications;

import static com.lookerservice.platform.notifications.internal.persistence.db.Tables.MESSAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.IntegrationTest;
import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;
import com.lookerservice.platform.notifications.internal.domain.RetryPolicy;
import com.lookerservice.platform.notifications.internal.persistence.OutgoingMessageRepository;
import com.lookerservice.platform.notifications.internal.persistence.db.tables.records.MessageRecord;
import com.lookerservice.platform.notifications.internal.sender.ChannelSender;
import com.lookerservice.platform.notifications.internal.usecase.DeliverDueMessages;
import com.lookerservice.platform.notifications.models.Template;
import com.lookerservice.platform.security.SecurityApi;

@IntegrationTest
class NotificationTests {

	private static final Template INVITED = new Template("worker_invited", "Join {business}",
			"{name}, {business} invited you as {job}.");
	private static final Map<String, String> VALUES = Map.of("business", "Kato $1 Plumbing", "name", "Amina", "job", "plumber");

	private final UUID user = UUID.randomUUID();
	private final List<String> sent = new ArrayList<>();
	private boolean serviceDown;

	@Autowired
	NotificationsApi notifications;

	@Autowired
	DSLContext db;

	@Autowired
	TransactionTemplate transaction;

	@Autowired
	OutgoingMessageRepository outgoing;

	@Autowired
	SecurityApi security;

	@Autowired
	MockMvc mvc;

	DeliverDueMessages delivery;

	@BeforeEach
	void useRecordingSenders() {
		// Undone after the test, like everything else here.
		db.deleteFrom(MESSAGE).execute();
		delivery = new DeliverDueMessages(outgoing, transaction,
				Stream.of(Channel.EMAIL, Channel.WHATSAPP, Channel.PUSH).<ChannelSender>map(RecordingSender::new).toList());
	}

	@Test
	void sendsEmailAndWhatsappOnceAndForgetsTheText() {
		notifications.email("amina@example.com", INVITED, VALUES);
		notifications.whatsapp("+256700000001", INVITED, VALUES);
		delivery.execute();
		delivery.execute();

		assertThat(sent).containsExactlyInAnyOrder(
				"EMAIL amina@example.com Join Kato $1 Plumbing | Amina, Kato $1 Plumbing invited you as plumber. [Amina, Kato $1 Plumbing, plumber]",
				"WHATSAPP +256700000001 Join Kato $1 Plumbing | Amina, Kato $1 Plumbing invited you as plumber. [Amina, Kato $1 Plumbing, plumber]");
		assertThat(messages()).hasSize(2).allSatisfy(message -> {
			assertThat(message.getStatus()).isEqualTo("SENT");
			assertThat(message.getBody()).isNull();
			assertThat(message.getParameters()).isNull();
		});
	}

	@Test
	void retriesLaterAndGivesUpInTheEnd() {
		serviceDown = true;
		notifications.email("amina@example.com", INVITED, VALUES);
		delivery.execute();
		assertThat(messages().getFirst().getStatus()).isEqualTo("PENDING");
		assertThat(messages().getFirst().getNextAttemptAt()).isAfter(OffsetDateTime.now().plusSeconds(5));

		for (int i = 1; i < RetryPolicy.MAX_ATTEMPTS; i++) {
			db.update(MESSAGE).set(MESSAGE.NEXT_ATTEMPT_AT, OffsetDateTime.now().minusSeconds(1)).execute();
			delivery.execute();
		}
		assertThat(messages().getFirst().getStatus()).isEqualTo("FAILED");
		assertThat(messages().getFirst().getAttempts()).isEqualTo(RetryPolicy.MAX_ATTEMPTS);
		assertThat(messages().getFirst().getBody()).isNull();
	}

	@Test
	void refusesMissingValuesAndLocalPhoneNumbers() {
		assertThatIllegalArgumentException().isThrownBy(() -> notifications.inApp(user, INVITED, Map.of("name", "Amina")));
		assertThatIllegalArgumentException().isThrownBy(() -> notifications.whatsapp("0700000001", INVITED, VALUES));
	}

	@Test
	void pushGoesToTheUsersDevices() throws Exception {
		notifications.push(user, INVITED, VALUES);
		assertThat(messages()).isEmpty();

		var other = UUID.randomUUID();
		device(put("/api/devices"), other, "phone-1");
		device(put("/api/devices"), user, "phone-1");
		device(put("/api/devices"), user, "phone-2");
		device(put("/api/devices"), user, "phone-3");
		device(post("/api/devices/remove"), user, "phone-3");
		device(post("/api/devices/remove"), other, "phone-2");
		notifications.push(user, INVITED, VALUES);
		notifications.push(other, INVITED, VALUES);
		delivery.execute();

		assertThat(sent).hasSize(2).anyMatch(s -> s.startsWith("PUSH phone-1")).anyMatch(s -> s.startsWith("PUSH phone-2"));
	}

	@Test
	void usersSeeAndReadOnlyTheirOwnMessages() throws Exception {
		notifications.inApp(user, INVITED, VALUES);
		notifications.inApp(user, INVITED, VALUES);
		var othersMessage = UUID.randomUUID();
		notifications.inApp(othersMessage, INVITED, VALUES);
		var foreign = db.select(MESSAGE.ID).from(MESSAGE).where(MESSAGE.USER_ID.eq(othersMessage)).fetchSingle(MESSAGE.ID);
		var own = db.select(MESSAGE.ID).from(MESSAGE).where(MESSAGE.USER_ID.eq(user)).fetch(MESSAGE.ID).getFirst();

		mvc.perform(get("/api/notifications").header("Authorization", bearer(user))).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].title").value("Join Kato $1 Plumbing"));
		mvc.perform(post("/api/notifications/" + foreign + "/read").header("Authorization", bearer(user)))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("notification_not_found"));
		mvc.perform(post("/api/notifications/" + own + "/read").header("Authorization", bearer(user)))
				.andExpect(status().isNoContent());
		expectUnread(1);
		mvc.perform(post("/api/notifications/read").header("Authorization", bearer(user))).andExpect(status().isNoContent());
		expectUnread(0);

		notifications.forget(user);
		assertThat(messages()).extracting(MessageRecord::getUserId).containsExactly(othersMessage);
	}

	private void expectUnread(int count) throws Exception {
		mvc.perform(get("/api/notifications/unread").header("Authorization", bearer(user)))
				.andExpect(jsonPath("$.count").value(count));
	}

	private void device(MockHttpServletRequestBuilder request, UUID owner,
			String token) throws Exception {
		mvc.perform(request.header("Authorization", bearer(owner)).contentType(MediaType.APPLICATION_JSON)
				.content("{\"pushToken\":\"" + token + "\"}")).andExpect(status().isNoContent());
	}

	private String bearer(UUID userId) {
		return "Bearer " + security.tokenForUser(userId, UUID.randomUUID()).value();
	}

	private List<MessageRecord> messages() {
		return db.selectFrom(MESSAGE).fetch();
	}

	private class RecordingSender implements ChannelSender {

		private final Channel channel;

		RecordingSender(Channel channel) {
			this.channel = channel;
		}

		@Override
		public Channel channel() {
			return channel;
		}

		@Override
		public void send(OutgoingMessage message) {
			if (serviceDown) {
				throw new IllegalStateException("service is down");
			}
			sent.add(channel + " " + message.destination() + " " + message.title() + " | " + message.body() + " "
					+ message.parameters());
		}

	}

}
