package com.lookerservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class LookerserviceApplicationTests {

	@Autowired
	JdbcClient jdbc;

	@Autowired
	MockMvc mvc;

	@Test
	void everyModuleAndHelperGetsItsOwnSchema() {
		var schemas = jdbc.sql("select schema_name from information_schema.schemata").query(String.class).list();
		assertThat(schemas).containsAll(ModuleMigrations.SCHEMAS);
	}

	@Test
	void eventLogLivesInTheEventsSchemaOnly() {
		var schemas = jdbc.sql("select table_schema from information_schema.tables where table_name = 'event_publication'")
				.query(String.class).list();
		assertThat(schemas).containsExactly("events");
	}

	/** Nothing may end up in public or in a schema that belongs to no module or helper. */
	@Test
	void everyTableIsInOneOfOurSchemas() {
		var strays = jdbc.sql("""
				select schemaname || '.' || tablename from pg_tables
				where schemaname not in ('pg_catalog', 'information_schema') and schemaname not in (:ours)""")
				.param("ours", ModuleMigrations.SCHEMAS).query(String.class).list();
		assertThat(strays).isEmpty();
		assertThat(jdbc.sql("""
				select schemaname || '.' || tablename from pg_tables
				where schemaname in ('audit', 'notifications', 'ratelimits', 'settings') and tablename <> 'flyway_schema_history'""")
				.query(String.class).list())
				.contains("audit.entry", "notifications.message", "notifications.device", "ratelimits.counter", "settings.setting");
	}

	@Test
	void onlyHealthAndDocsAreOpen() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
		mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
		mvc.perform(get("/anything-else")).andExpect(status().isUnauthorized());
	}

}
