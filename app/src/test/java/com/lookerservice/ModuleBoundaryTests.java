package com.lookerservice;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/** Fails the build when a module or platform helper uses another one's internals. Needs no database. */
class ModuleBoundaryTests {

	private final ApplicationModules modules = ApplicationModules.of(LookerserviceApplication.class);
	private final JavaClasses classes = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPackages("com.lookerservice");

	@Test
	void modulesDoNotUseEachOthersInternals() {
		modules.verify();
	}

	@Test
	void everyModuleAndHelperHasASchema() {
		assertThat(modules.stream().map(module -> module.getBasePackage().getLocalName()))
				.containsExactlyInAnyOrderElementsOf(ModuleMigrations.SCHEMAS);
	}

	@Test
	void onlyPersistenceTalksToTheDatabase() {
		noClasses().that().resideInAPackage("com.lookerservice..").and().resideOutsideOfPackage("..internal.persistence..")
				.should().dependOnClassesThat().resideInAnyPackage("org.jooq..", "org.springframework.jdbc..")
				.check(classes);
	}

	@Test
	void domainDoesNotDependOnTheOtherFolders() {
		noClasses().that().resideInAPackage("..internal.domain..")
				.should().dependOnClassesThat().resideInAnyPackage("..internal.usecase..", "..internal.persistence..", "..internal.web..")
				.check(classes);
	}

}
