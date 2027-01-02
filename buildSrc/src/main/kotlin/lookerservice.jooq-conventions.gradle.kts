// Generates jOOQ classes from the project's own Flyway files, so building needs no database.
plugins {
	java
	id("org.jooq.jooq-codegen-gradle")
}

val migrations = layout.projectDirectory.dir("src/main/resources/db/migration/${project.name}")
val basePackage = if (projectDir.parentFile.name == "platform") "com.lookerservice.platform" else "com.lookerservice"

dependencies {
	"jooqCodegen"("org.jooq:jooq-meta-extensions:3.21.10")
}

jooq {
	configuration {
		generator {
			database {
				name = "org.jooq.meta.extensions.ddl.DDLDatabase"
				properties {
					property {
						key = "scripts"
						value = migrations.asFile.invariantSeparatorsPath + "/*.sql"
					}
					property {
						key = "sort"
						value = "flyway"
					}
					property {
						key = "defaultNameCase"
						value = "lower"
					}
					property {
						key = "unqualifiedSchema"
						value = "public"
					}
				}
				forcedTypes {
					forcedType {
						// The generator reads jsonb columns as json. We only use jsonb.
						name = "JSONB"
						includeTypes = "(?i:json)"
					}
				}
				schemata {
					schema {
						// Flyway files leave the schema out; the generated classes always name it.
						inputSchema = "PUBLIC"
						outputSchema = project.name
					}
				}
			}
			target {
				packageName = "$basePackage.${project.name}.internal.persistence.db"
			}
		}
	}
}

// Editors such as VS Code only see the generated classes when their folder is listed here.
sourceSets.main {
	java.srcDir(layout.buildDirectory.dir("generated-sources/jooq"))
}

tasks.named("jooqCodegen") {
	inputs.dir(migrations)
}

tasks.named("compileJava") {
	dependsOn("jooqCodegen")
}
