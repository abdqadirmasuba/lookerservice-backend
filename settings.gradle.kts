rootProject.name = "lookerservice"

include("app")

// Helpers shared by every module. Platform is only the folder that holds them.
listOf("events", "notifications", "audit", "jobs", "settings", "ratelimits", "security", "errors").forEach { helper ->
	include(helper)
	project(":$helper").projectDir = file("platform/$helper")
}

// Business modules. See README.md for the layers.
listOf(
	// Foundations
	"identity", "staff", "catalog", "geo", "media",
	// Providers
	"membership", "provider", "offering",
	// Trust, contact and money
	"vetting", "engagement", "billing",
	// Reach and reporting
	"discovery", "insights",
).forEach { module ->
	include(module)
	project(":$module").projectDir = file("modules/$module")
}
