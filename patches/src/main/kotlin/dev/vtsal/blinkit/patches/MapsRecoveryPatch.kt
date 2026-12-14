package dev.vtsal.blinkit.patches

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption

private val mapsTarget = Compatibility(
    name = "Blinkit", packageName = "com.grofers.customerapp",
    apkFileType = ApkFileType.APKM, appIconColor = 0xF8CB46,
    targets = listOf(AppTarget(version = "18.44.0",
        versionCodes = mapOf(SupportedAbi.ARM64_V8A to 280180440), isExperimental = false))
)

@Suppress("unused")
val restoreMapsWithOwnKey = patch(
    name = "Restore maps with your own API key",
    description = "Uses your authorized Google Maps SDK for Android key. Leave the key blank to keep the original configuration.",
    default = true
) {
    compatibleWith(mapsTarget)
    val mapsKey by stringOption(
        key = "mapsApiKey",
        title = "Google Maps API key",
        description = "Use your own Maps SDK for Android key. Restrict it to the patched app package and Morphe signing SHA-1. Billing must be enabled. Leave blank to skip key replacement. Do not share the key.",
        required = false
    )
    execute {
        document("AndroidManifest.xml").use { MapsManifestPolicy.replace(it, mapsKey) }
    }
}

@Suppress("unused")
val mapsDiagnosticControl = patch(
    name = "Maps diagnostic control",
    description = "Validates the Maps manifest without changing app features. For isolated diagnosis, select only this patch.",
    default = true
) {
    compatibleWith(mapsTarget)
    execute {
        // Exercise manifest decoding without changing the Maps key or adding
        // extension code. The patcher can still rebuild and re-sign the APK.
        document("AndroidManifest.xml").use { MapsManifestPolicy.entry(it) }
    }
}
