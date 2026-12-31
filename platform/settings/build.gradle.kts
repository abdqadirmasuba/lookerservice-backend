plugins {
	id("lookerservice.platform-conventions")
}

dependencies {
	implementation(project(":audit"))
	implementation(project(":errors"))
	implementation(project(":security"))
}
