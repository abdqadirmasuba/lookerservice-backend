plugins {
	id("lookerservice.platform-conventions")
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")

	testImplementation(project(":errors"))
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
}
