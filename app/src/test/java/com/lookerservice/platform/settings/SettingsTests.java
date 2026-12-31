package com.lookerservice.platform.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.lookerservice.IntegrationTest;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.platform.settings.models.Setting;

@IntegrationTest
class SettingsTests {

	private final UUID staffId = UUID.randomUUID();

	@Autowired
	SettingsApi settings;

	@Autowired
	Setting testSetting;

	@Autowired
	SecurityApi security;

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Test
	void staffChangeASettingAndItIsAudited() throws Exception {
		assertThat(settings.number(testSetting)).isEqualTo(7);

		change("test.days", "9", "settings.write").andExpect(status().isOk()).andExpect(jsonPath("$.value").value("9"));
		change("test.days", "10", "settings.write").andExpect(status().isOk());

		assertThat(settings.number(testSetting)).isEqualTo(10);
		var audited = jdbc.sql("""
				select actor_kind || ' ' || (before_value->>'value') || ' ' || (after_value->>'value') from audit.entry
				where action = 'setting.changed' and actor_id = ? order by (after_value->>'value')::int""")
				.param(staffId).query(String.class).list();
		assertThat(audited).containsExactly("STAFF 7 9", "STAFF 9 10");
		mvc.perform(get("/api/admin/settings").header("Authorization", bearer("settings.read")))
				.andExpect(jsonPath("$[?(@.key == 'test.days')].value").value("10"));
	}

	@Test
	void badChangesAreRefused() throws Exception {
		change("test.days", "soon", "settings.write").andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("setting_value_invalid"));
		change("no.such", "1", "settings.write").andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("setting_not_found"));
		change("test.days", "1", "settings.read").andExpect(status().isForbidden());
	}

	private ResultActions change(String key, String value, String permission) throws Exception {
		return mvc.perform(put("/api/admin/settings/" + key).header("Authorization", bearer(permission))
				.contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"" + value + "\"}"));
	}

	private String bearer(String permission) {
		return "Bearer " + security.tokenForStaff(staffId, UUID.randomUUID(), Set.of(permission)).value();
	}

}
