package dev.vtsal.blinkit.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

private const val BMAP = "Lcom/blinkit/commons/ui/base/gms/BMapView;"
private const val CRYSTAL = "Lcom/blinkit/commons/ui/base/gms/CrystalMapFragment;"
private const val GOOGLE = "Lcom/google/android/gms/maps/g;"
private const val BRIDGE = "Ldev/vtsal/blinkit/extension/OsmMapBridge;"

private const val LEGACY = "Lcom/blinkit/consumerapp/ui/screens/address/map/MapFragment;"
private object LegacyMapReady : Fingerprint(
    definingClass = "Lcom/blinkit/commons/ui/base/gms/e;", name = "a",
    parameters = listOf(GOOGLE), returnType = "V")
private object LegacyMapCreate : Fingerprint(
    definingClass = LEGACY, name = "Z2",
    parameters = listOf("Landroid/os/Bundle;"), returnType = "V")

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
        // Legacy address screen owns a separate MapView (b2) and map (T1).
        // e.a is a shared callback: instrument ONLY the verified T1 field store,
        // not the other switch branches. Original code-unit 203, v6 -> v5.T1.
        val ready = LegacyMapReady.method
        check(ready.accessFlags == 0x11 && ready.implementation?.registerCount == 7)
        val site = checkNotNull(ready.implementation).instructions.withIndex().single { (_, i) ->
            val ref = (i as? ReferenceInstruction)?.reference as? FieldReference
            i.opcode == Opcode.IPUT_OBJECT && ref?.definingClass == LEGACY &&
                ref.name == "T1" && ref.type == GOOGLE
        }
        val store = site.value as TwoRegisterInstruction
        check(store.registerA == 6 && store.registerB == 5)
        ready.addInstructions(site.index + 1,
            "invoke-static {v5, v6}, $BRIDGE->attachLegacy(Ljava/lang/Object;Ljava/lang/Object;)V")
        // Also observe the view creation, covering delayed map-ready delivery.
        val create = LegacyMapCreate.method
        check(create.accessFlags == 0x11 && create.implementation?.registerCount == 7)
        val end = checkNotNull(create.implementation).instructions.withIndex()
            .single { it.value.opcode == Opcode.RETURN_VOID }.index
        create.addInstructions(end,
            "invoke-static/range {p0 .. p0}, $BRIDGE->observeLegacy(Ljava/lang/Object;)V")
        OsmAssets.install()
    }
}
