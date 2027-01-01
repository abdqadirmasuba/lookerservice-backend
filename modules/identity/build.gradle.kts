plugins {
	id("lookerservice.module-conventions")
}

dependencies {
	// Platform helpers
	implementation(project(":audit"))
	implementation(project(":errors"))
	implementation(project(":notifications"))
	implementation(project(":ratelimits"))
	implementation(project(":security"))
	implementation(project(":settings"))

	// Checks the signature of Google ID tokens.
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
}
