package com.lookerservice;

import java.util.List;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gives each platform helper and module its own schema, migration folder and Flyway history table.
 * Their files go in {@code db/migration/<name>}.
 */
@Configuration(proxyBeanMethods = false)
class ModuleMigrations {

	static final List<String> SCHEMAS = List.of(
			// Platform helpers
			"events", "notifications", "audit", "jobs", "settings", "ratelimits", "security", "errors",
			// Modules
			"identity", "staff", "catalog", "geo", "media",
			"membership", "provider", "offering",
			"vetting", "engagement", "billing",
			"discovery", "insights");

	@Bean
	FlywayMigrationStrategy migrateEachSchema() {
		return flyway -> SCHEMAS.forEach(schema -> Flyway.configure()
				.configuration(flyway.getConfiguration())
				.schemas(schema)
				.defaultSchema(schema)
				.locations("classpath:db/migration/" + schema)
				.load()
				.migrate());
	}

}
