plugins {
	id("lookerservice.module-conventions")
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-mail")
	implementation("org.springframework.boot:spring-boot-starter-restclient")
	implementation("org.springframework.modulith:spring-modulith-starter-jdbc")
}
