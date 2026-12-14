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
private object LegacyMapBind : Fingerprint(definingClass = LEGACY, name = "S3",
    parameters = listOf("Landroid/os/Bundle;"), returnType = "V")
private object LegacyMapCreate : Fingerprint(
    definingClass = LEGACY, name = "Z2",
    parameters = listOf("Landroid/os/Bundle;"), returnType = "V")

private const val LATLNG = "Lcom/google/android/gms/maps/model/LatLng;"
private const val CAMERA = "Lcom/google/android/gms/maps/model/CameraPosition;"
private object LegacyCameraMove : Fingerprint(definingClass = LEGACY, name = "i4",
    parameters = listOf(LATLNG, "F"), returnType = "V")
private object LegacyCameraRead : Fingerprint(definingClass = LEGACY, name = "b4",
    parameters = listOf("I"), returnType = CAMERA)
private object LegacyCameraIdle : Fingerprint(
    definingClass = "Lcom/blinkit/consumerapp/ui/screens/address/map/h;", name = "c",
    parameters = emptyList(), returnType = "V")
private object LegacyConfirm : Fingerprint(definingClass = LEGACY, name = "Z3",
    parameters = emptyList(), returnType = "V")

private const val SNIPPET = "Lcom/blinkit/commons/ui/ui/snippets/mapSnippet/MapSnippetVH;"
private const val SNIPPET_DATA = "Lcom/blinkit/commons/ui/ui/snippets/mapSnippet/MapSnippetData;"
private object MapSnippetBind : Fingerprint(definingClass = SNIPPET, name = "setData",
    parameters = listOf(SNIPPET_DATA), returnType = "V")
private object CrystalCreate : Fingerprint(definingClass = CRYSTAL, name = "onCreateView",
    parameters = listOf("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;"),
    returnType = "Landroid/view/View;")
private object NativeMapAttached : Fingerprint(definingClass = BMAP, name = "onAttachedToWindow",
    parameters = emptyList(), returnType = "V")
private object NativeMapData : Fingerprint(definingClass = BMAP, name = "setData",
    parameters = listOf("Lcom/blinkit/commons/ui/base/data/MapData;"), returnType = "V")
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
        // S3 installs b2 into the actual screen hierarchy; Z2 creates it earlier.
        val bind = LegacyMapBind.method
        check(bind.accessFlags == 0x11 && bind.implementation?.registerCount == 29)
        bind.addInstructions(0, "invoke-static/range {p0 .. p0}, $BRIDGE->rebindLegacy(Ljava/lang/Object;)V")
        // Address selection must not rely on a frozen Google camera. Capture
        // genuine app-selected coordinates; stock movement remains as fallback.
        val move = LegacyCameraMove.method
        check(move.accessFlags == 0x11 && move.implementation?.registerCount == 8)
        move.addInstructions(0, "invoke-static/range {p0 .. p2}, $BRIDGE->legacyMove(Ljava/lang/Object;Ljava/lang/Object;F)V")
        val read = LegacyCameraRead.method
        check(read.accessFlags == 0x11 && read.implementation?.registerCount == 8)
        read.addInstructions(0, """
            invoke-static {p0}, $BRIDGE->legacyCamera(Ljava/lang/Object;)Ljava/lang/Object;
            move-result-object v0
            if-eqz v0, :stock_camera
            check-cast v0, $CAMERA
            return-object v0
            :stock_camera
            nop
        """.trimIndent())
        val idle = LegacyCameraIdle.method
        check(idle.accessFlags == 1 && idle.implementation?.registerCount == 16)
        idle.addInstructions(0, """
            invoke-static/range {p0 .. p0}, $BRIDGE->suppressLegacyIdle(Ljava/lang/Object;)Z
            move-result v0
            if-eqz v0, :stock_idle
            return-void
            :stock_idle
            nop
        """.trimIndent())
        val confirm = LegacyConfirm.method
        check(confirm.accessFlags == 0x11 && confirm.implementation?.registerCount == 9)
        confirm.addInstructions(0, """
            invoke-static {p0}, $BRIDGE->allowLegacyConfirm(Ljava/lang/Object;)Z
            move-result v0
            if-nez v0, :stock_confirm
            return-void
            :stock_confirm
            nop
        """.trimIndent())
        // Shared map widgets may be reused or rebound without a second
        // map-ready callback. Observe their original attachment and data bind.
        val attached = NativeMapAttached.method
        check(attached.accessFlags == 0x11 && attached.implementation?.registerCount == 4)
        attached.addInstructions(0,
            "invoke-static/range {p0 .. p0}, $BRIDGE->observeView(Ljava/lang/Object;)V")
        val data = NativeMapData.method
        check(data.accessFlags == 1 && data.implementation?.registerCount == 27)
        data.addInstructions(0,
            "invoke-static/range {p0 .. p1}, $BRIDGE->bindMapData(Ljava/lang/Object;Ljava/lang/Object;)V")
        // MapSnippetData includes a separate draggable marker not present in MapData.
        val snippet = MapSnippetBind.method
        check(snippet.accessFlags == 1 && snippet.implementation?.registerCount == 52)
        snippet.addInstructions(0,
            "invoke-static/range {p0 .. p1}, $BRIDGE->bindMapSnippet(Ljava/lang/Object;Ljava/lang/Object;)V")
        // CrystalMapFragment creates a view before a Google map may be ready.
        val crystalCreate = CrystalCreate.method
        check(crystalCreate.accessFlags == 0x11 && crystalCreate.implementation?.registerCount == 7)
        crystalCreate.addInstructions(0,
            "invoke-static/range {p0 .. p0}, $BRIDGE->observeCrystal(Ljava/lang/Object;)V")
        OsmAssets.install()
    }
}
