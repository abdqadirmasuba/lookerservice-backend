// Applied to every helper under platform/, and to every module: the libraries they all need.
plugins {
	id("lookerservice.java-conventions")
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-jooq")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.modulith:spring-modulith-starter-core")
	annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
}

// Generate jOOQ classes as soon as the project has a migration.
// Not for events: Spring Modulith reads and writes that table itself.
if (project.name != "events" && !fileTree("src/main/resources/db/migration/${project.name}") { include("*.sql") }.isEmpty) {
	apply(plugin = "lookerservice.jooq-conventions")
}
