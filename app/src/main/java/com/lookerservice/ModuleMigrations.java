package com.lookerservice;

import java.util.List;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gives each module its own schema, migration folder and Flyway history table.
 * Files for a module go in its {@code db/migration/<module>} folder.
 */
@Configuration(proxyBeanMethods = false)
class ModuleMigrations {

	static final List<String> SCHEMAS = List.of(
			"platform",
			"identity", "staff", "catalog", "geo", "media",
			"membership", "provider", "offering",
			"vetting", "engagement", "billing",
			"discovery", "insights");

	@Bean
	FlywayMigrationStrategy migrateEachModule() {
		return flyway -> SCHEMAS.forEach(schema -> Flyway.configure()
				.configuration(flyway.getConfiguration())
				.schemas(schema)
				.defaultSchema(schema)
				.locations("classpath:db/migration/" + schema)
				.load()
				.migrate());
	}

}
