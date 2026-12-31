// Applied to every module under modules/. A module may use every platform helper.
plugins {
	id("lookerservice.platform-conventions")
}

dependencies {
	rootProject.subprojects
		.filter { it.projectDir.parentFile.name == "platform" }
		.forEach { implementation(project(it.path)) }
}
