plugins {
	`kotlin-dsl`
}

repositories {
	gradlePluginPortal()
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-gradle-plugin:4.2.1")
	implementation("io.spring.gradle:dependency-management-plugin:1.1.7")
	implementation("org.jooq:jooq-codegen-gradle:3.21.10")
	implementation("org.jooq:jooq-meta:3.21.10")
}
