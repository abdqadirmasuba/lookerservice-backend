plugins {
	id("lookerservice.platform-conventions")
}

dependencies {
	implementation(project(":errors"))
	implementation(project(":security"))
	implementation("org.springframework.boot:spring-boot-starter-mail")
	implementation("org.springframework.boot:spring-boot-starter-restclient")
}
