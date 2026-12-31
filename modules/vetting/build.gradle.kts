plugins {
	id("lookerservice.module-conventions")
}

dependencies {
	implementation(project(":identity"))
	implementation(project(":staff"))
	implementation(project(":catalog"))
	implementation(project(":geo"))
	implementation(project(":media"))
	implementation(project(":membership"))
	implementation(project(":provider"))
	implementation(project(":offering"))
	// Same layer, one way only: vetting checks that the verification fee is paid.
	implementation(project(":billing"))
}
