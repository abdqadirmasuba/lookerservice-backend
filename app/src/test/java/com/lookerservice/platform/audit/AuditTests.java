package com.lookerservice.platform.audit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.IntegrationTest;
import com.lookerservice.platform.security.SecurityApi;

@IntegrationTest
class AuditTests {

	@Autowired
	AuditApi audit;

	@Autowired
	SecurityApi security;

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Test
	void staffWithPermissionCanSearch() throws Exception {
		var target = UUID.randomUUID();
		audit.record("probe.changed", "probe", target, Map.of("name", "old"), Map.of("name", "new"));
		audit.record("probe.changed", "probe", UUID.randomUUID(), null, null);

		var reader = security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(), Set.of("audit.read")).value();
		mvc.perform(get("/api/admin/audit").param("targetType", "probe").param("targetId", target.toString())
				.param("from", "2020-01-01T00:00:00Z").header("Authorization", "Bearer " + reader))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].before.name").value("old"))
				.andExpect(jsonPath("$[0].after.name").value("new"));
		mvc.perform(get("/api/admin/audit").param("size", "1000").header("Authorization", "Bearer " + reader))
				.andExpect(status().isBadRequest());

		var other = security.tokenForStaff(UUID.randomUUID(), UUID.randomUUID(), Set.of()).value();
		mvc.perform(get("/api/admin/audit").header("Authorization", "Bearer " + other)).andExpect(status().isForbidden());
	}

	@Test
	void entriesCannotBeChanged() {
		audit.record("probe.changed", "probe", 1, null, null);
		assertThatThrownBy(() -> jdbc.sql("update audit.entry set action = 'x'").update())
				.hasStackTraceContaining("audit entries can only be added");
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void refusesToRecordOutsideATransaction() {
		assertThatThrownBy(() -> audit.record("probe.changed", "probe", 1, null, null))
				.isInstanceOf(IllegalTransactionStateException.class);
	}

}
