plugins {
	id("lookerservice.module-conventions")
}

dependencies {
	// Platform helpers
	implementation(project(":audit"))
	implementation(project(":errors"))
	implementation(project(":ratelimits"))
	implementation(project(":security"))

	// Cloudflare R2 speaks the same language as Amazon S3. The small HTTP client replaces the two big ones.
	implementation("software.amazon.awssdk:s3:2.61.10") {
		exclude(group = "software.amazon.awssdk", module = "netty-nio-client")
		exclude(group = "software.amazon.awssdk", module = "apache-client")
		exclude(group = "software.amazon.awssdk", module = "apache5-client")
	}
	implementation("software.amazon.awssdk:url-connection-client:2.61.10")
	// Shrinks photos, and turns them the right way up.
	implementation("net.coobird:thumbnailator:0.4.21")
}
