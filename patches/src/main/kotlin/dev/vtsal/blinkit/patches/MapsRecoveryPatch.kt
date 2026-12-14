package dev.vtsal.blinkit.patches

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch

private val mapsTarget = Compatibility(
    name = "Blinkit", packageName = "com.grofers.customerapp",
    apkFileType = ApkFileType.APKM, appIconColor = 0xF8CB46,
    targets = listOf(AppTarget(version = "18.44.0",
        versionCodes = mapOf(SupportedAbi.ARM64_V8A to 280180440), isExperimental = false))
)

@Suppress("unused")
val preserveMapsConfiguration = patch(
    name = "Preserve map configuration",
    description = "Preserves Blinkit's existing Maps configuration during resource rebuilding.",
    default = true
) {
    compatibleWith(mapsTarget)
    execute {
        // Use only the value already present in the user's original APK.
        // No credential option, hardcoded key, or change to signing identity.
        document("res/values/strings.xml").use { strings ->
            document("AndroidManifest.xml").use { manifest ->
                MapsManifestPolicy.preserve(manifest, strings)
            }
        }
    }
}
