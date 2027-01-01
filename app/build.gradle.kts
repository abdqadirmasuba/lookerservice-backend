plugins {
	id("lookerservice.java-conventions")
	id("org.springframework.boot")
}

dependencies {
	// The app only assembles the parts, so it depends on every module and platform helper.
	rootProject.subprojects.filter { it != project }.forEach { implementation(project(it.path)) }

	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.springframework.boot:spring-boot-starter-jooq")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.modulith:spring-modulith-starter-core")
	implementation("org.flywaydb:flyway-database-postgresql")
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1")
	runtimeOnly("org.postgresql:postgresql")
	runtimeOnly("org.springframework.modulith:spring-modulith-actuator")
	runtimeOnly("org.springframework.modulith:spring-modulith-observability-core")

	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.modulith:spring-modulith-starter-test")
	// Signs test ID tokens in the way Google does.
	testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
}

// Run from the root folder, where .env is.
tasks.named<org.springframework.boot.gradle.tasks.run.BootRun>("bootRun") {
	workingDir = rootDir
}

tasks.named<Test>("test") {
	workingDir = rootDir
	// The database is outside Gradle's view, so always run these again.
	outputs.upToDateWhen { false }
}
