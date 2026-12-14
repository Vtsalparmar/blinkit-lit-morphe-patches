package dev.vtsal.blinkit.patches

import javax.xml.parsers.DocumentBuilderFactory
import java.io.ByteArrayInputStream

private const val NS = "http://schemas.android.com/apk/res/android"
private const val KEY = "TEST_ONLY_012345678901234567890123456789"
private const val META = "<meta-data android:name=\"com.google.android.geo.API_KEY\" android:value=\"@string/maps_key\"/>"
private const val OTHER = "<meta-data android:name=\"other\" android:value=\"unchanged\"/>"
private fun manifest(entries: String = META + OTHER, pkg: String = "com.grofers.customerapp") =
    DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(
        ByteArrayInputStream("<manifest xmlns:android=\"$NS\" package=\"$pkg\"><application>$entries</application></manifest>".toByteArray()))
private fun rejects(block: () -> Unit) { check(runCatching(block).isFailure) }
fun main() {
    val original = manifest()
    check(MapsManifestPolicy.entry(original).getAttributeNS(NS, "value") == "@string/maps_key")
    MapsManifestPolicy.replace(original, "  $KEY  ")
    check(MapsManifestPolicy.entry(original).getAttributeNS(NS, "value") == KEY)
    check((original.getElementsByTagName("meta-data").item(1) as org.w3c.dom.Element).getAttributeNS(NS, "value") == "unchanged")
    for (blank in listOf(null, "", "   ")) {
        val untouched = manifest()
        MapsManifestPolicy.replace(untouched, blank)
        check(MapsManifestPolicy.entry(untouched).getAttributeNS(NS, "value") == "@string/maps_key")
    }
    rejects { MapsManifestPolicy.replace(manifest(), "abc") }
    rejects { MapsManifestPolicy.replace(manifest(), KEY + "<") }
    rejects { MapsManifestPolicy.replace(manifest(OTHER), KEY) }
    rejects { MapsManifestPolicy.replace(manifest(META + META), KEY) }
    rejects { MapsManifestPolicy.replace(manifest(pkg = "other"), KEY) }
    rejects { MapsManifestPolicy.replace(manifest(META.replace("android:value", "android:resource")), KEY) }
    rejects { MapsManifestPolicy.replace(manifest(META + META.replace("com.google.android.geo.API_KEY", "com.google.android.maps.v2.API_KEY")), KEY) }
    println("Maps manifest policy: 13 checks passed")
}
