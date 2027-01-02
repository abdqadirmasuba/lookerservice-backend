plugins {
	id("lookerservice.module-conventions")
}

dependencies {
	// Platform helpers
	implementation(project(":audit"))
	implementation(project(":errors"))
	implementation(project(":security"))
}
