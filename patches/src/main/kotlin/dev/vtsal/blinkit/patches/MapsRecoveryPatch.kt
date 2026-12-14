package dev.vtsal.blinkit.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

private const val BMAP = "Lcom/blinkit/commons/ui/base/gms/BMapView;"
private const val CRYSTAL = "Lcom/blinkit/commons/ui/base/gms/CrystalMapFragment;"
private const val GOOGLE = "Lcom/google/android/gms/maps/g;"
private const val BRIDGE = "Ldev/vtsal/blinkit/extension/OsmMapBridge;"

private object NativeMapReady : Fingerprint(definingClass = BMAP, name = "T0",
    parameters = listOf(BMAP, GOOGLE), returnType = "V")
private object CrystalReady : Fingerprint(definingClass = CRYSTAL, name = "a",
    parameters = listOf(GOOGLE), returnType = "V")

private object OsmAssets {
    fun install() {
        for (name in listOf("index.html", "map.js", "maplibre-gl.js", "maplibre-gl.css", "LICENSE.txt")) {
            checkNotNull(OsmAssets::class.java.getResourceAsStream("/blinkit/osm/$name")) {
                "Missing packaged map asset: $name"
            }.use { source ->
                val dest = resourceFile("assets/vtsal_osm/$name", copy = false)
                dest.parentFile?.mkdirs()
                dest.outputStream().use { source.copyTo(it) }
            }
        }
    }
}

@Suppress("unused")
val openStreetMap = patch(
    name = "Fix maps",
    description = "Displays OpenStreetMap-based maps while preserving Blinkit's native map controls. Uses OpenFreeMap tiles without an API key.",
    default = true
) {
    compatibleWith(Compatibility(name = "Blinkit", packageName = "com.grofers.customerapp",
        apkFileType = ApkFileType.APKM, appIconColor = 0xF8CB46,
        targets = listOf(AppTarget(version = "18.44.0",
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to 280180440), isExperimental = false))))
    extendWith("extensions/extension.mpe")
    execute {
        val view = NativeMapReady.method
        val fragment = CrystalReady.method
        // Exact classes, method descriptors, flags and registers from build 280180440.
        check(view.accessFlags == 0x19 && view.implementation?.registerCount == 6)
        check(fragment.accessFlags == 0x11 && fragment.implementation?.registerCount == 7)
        view.addInstructions(0, "invoke-static/range {p0 .. p1}, $BRIDGE->attachView(Ljava/lang/Object;Ljava/lang/Object;)V")
        fragment.addInstructions(0, "invoke-static/range {p0 .. p1}, $BRIDGE->attachFragment(Ljava/lang/Object;Ljava/lang/Object;)V")
        OsmAssets.install()
    }
}
