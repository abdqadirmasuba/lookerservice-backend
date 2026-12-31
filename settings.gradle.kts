rootProject.name = "lookerservice"

include("app")

// One subproject per module. See README.md for what each one owns.
listOf(
	"platform",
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
