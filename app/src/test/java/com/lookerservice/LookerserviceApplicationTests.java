package com.lookerservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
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

	@Test
	void onlyHealthAndDocsAreOpen() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
		mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
		mvc.perform(get("/anything-else")).andExpect(status().isUnauthorized());
	}

}
