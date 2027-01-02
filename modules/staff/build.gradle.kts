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
}
