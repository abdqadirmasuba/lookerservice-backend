package com.lookerservice.membership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.IntegrationTest;
import com.lookerservice.identity.models.UserDeleted;
import com.lookerservice.membership.internal.usecase.owner.LeaveAll;
import com.lookerservice.membership.models.OwnerLeft;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.errors.ApiException;

@IntegrationTest
@RecordApplicationEvents
class MembershipTests {

	private final UUID user = UUID.randomUUID();
	private final ProfileRef company = ProfileRef.company(UUID.randomUUID());
	private final ProfileRef business = ProfileRef.provider(UUID.randomUUID());

	@Autowired
	MembershipApi membership;

	@Autowired
	LeaveAll leaveAll;

	@Autowired
	ApplicationEvents events;

	@Autowired
	ApplicationEventPublisher publisher;

	@Autowired
	TransactionTemplate transaction;

	@Autowired
	JdbcClient jdbc;

	@Test
	void anAccountOwnsOneAndEachHasOneOwner() {
		assertThat(membership.findOwned(user)).isEmpty();
		membership.addOwner(user, company);
		assertThat(membership.findOwned(user)).contains(company);
		refused(() -> membership.addOwner(user, business));
		refused(() -> membership.addOwner(UUID.randomUUID(), company));

		membership.endAll(company);
		assertThat(membership.findOwned(user)).isEmpty();
		membership.addOwner(user, business);
		assertThat(membership.findOwned(user)).contains(business);
	}

	@Test
	void theOwnerOfACompanyManagesItsBusinesses() {
		membership.addOwner(user, company);
		assertThat(membership.canManage(user, List.of(business, company))).isTrue();
		assertThat(membership.canManage(user, List.of(business))).isFalse();
		assertThat(membership.canManage(UUID.randomUUID(), List.of(business, company))).isFalse();
		assertThat(membership.canManage(user, List.of())).isFalse();
		// The same id, but of something else.
		assertThat(membership.canManage(user, List.of(ProfileRef.provider(company.id())))).isFalse();
	}

	@Test
	void aDeletedAccountManagesNothing() {
		membership.addOwner(user, business);
		leaveAll.execute(user);
		leaveAll.execute(user);
		assertThat(membership.canManage(user, List.of(business))).isFalse();
		assertThat(events.stream(OwnerLeft.class)).containsExactly(new OwnerLeft(business));
	}

	/** Events are delivered after a real commit, so this one saves its data and deletes it again. */
	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void deletingAnAccountReachesMembership() throws Exception {
		try {
			jdbc.sql("insert into membership.manager (user_id, profile_type, profile_id, role) values (?, 'PROVIDER', ?, 'OWNER')")
					.params(user, business.id()).update();
			transaction.executeWithoutResult(status -> publisher.publishEvent(new UserDeleted(user)));
			for (int i = 0; i < 100 && membership.findOwned(user).isPresent(); i++) {
				Thread.sleep(50);
			}
			assertThat(membership.findOwned(user)).isEmpty();
		}
		finally {
			jdbc.sql("delete from membership.manager where user_id = ?").param(user).update();
		}
	}

	private static void refused(Runnable action) {
		assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class,
				ex -> assertThat(ex.getBody().getProperties()).containsEntry("code", "already_owner"));
	}

}
