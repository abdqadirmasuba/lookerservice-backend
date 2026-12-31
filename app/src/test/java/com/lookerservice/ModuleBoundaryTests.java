package com.lookerservice;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Fails the build when a module uses another module's internals. Needs no database. */
class ModuleBoundaryTests {

	private final ApplicationModules modules = ApplicationModules.of(LookerserviceApplication.class);

	@Test
	void modulesOnlyUseEachOthersApi() {
		modules.verify();
	}

	@Test
	void everyModuleHasASchema() {
		assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
				.containsExactlyInAnyOrderElementsOf(ModuleMigrations.SCHEMAS);
	}

}
