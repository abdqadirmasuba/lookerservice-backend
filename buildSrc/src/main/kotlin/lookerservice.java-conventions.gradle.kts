import org.springframework.boot.gradle.plugin.SpringBootPlugin

// Applied to every subproject: Java version, library versions and test setup.
plugins {
	java
	id("io.spring.dependency-management")
}

group = rootProject.group
version = rootProject.version

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencyManagement {
	imports {
		mavenBom(SpringBootPlugin.BOM_COORDINATES)
		mavenBom("org.springframework.modulith:spring-modulith-bom:2.2.0")
	}
}

dependencies {
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
	options.encoding = "UTF-8"
	// Spring reads parameter names, for example to match a path variable.
	options.compilerArgs.add("-parameters")
}

tasks.withType<Test> {
	useJUnitPlatform()
}
