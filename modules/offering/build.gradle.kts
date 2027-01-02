plugins {
	id("lookerservice.module-conventions")
}

dependencies {
	// Platform helpers
	implementation(project(":audit"))
	implementation(project(":errors"))
	implementation(project(":ratelimits"))
	implementation(project(":security"))

	// Modules below this one
	implementation(project(":identity"))
	implementation(project(":staff"))
	implementation(project(":catalog"))
	implementation(project(":geo"))
	implementation(project(":media"))
	implementation(project(":membership"))
	implementation(project(":provider"))

	// Listens to events of other modules.
	implementation("org.springframework.modulith:spring-modulith-events-api")
}
