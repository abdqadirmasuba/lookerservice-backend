// Applied to every module under modules/: the libraries any module needs, plus platform.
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

	if (project.name != "platform") {
		implementation(project(":platform"))
	}
}
