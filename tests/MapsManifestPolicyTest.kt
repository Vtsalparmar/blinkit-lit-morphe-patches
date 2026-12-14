package dev.vtsal.blinkit.patches

import javax.xml.parsers.DocumentBuilderFactory
import java.io.ByteArrayInputStream
import org.w3c.dom.Element

private const val NS = "http://schemas.android.com/apk/res/android"
private val FAKE = "AIza" + "x".repeat(35)
private const val META = "<meta-data android:name=\"com.google.android.geo.API_KEY\" android:value=\"@string/maps_api_key\"/>"
private const val OTHER = "<meta-data android:name=\"other\" android:value=\"unchanged\"/>"
private fun parse(xml: String) = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray()))
private fun manifest(entries: String = META + OTHER, pkg: String = "com.grofers.customerapp") =
    parse("<manifest xmlns:android=\"$NS\" package=\"$pkg\"><application>$entries</application></manifest>")
private fun resources(value: String = FAKE) = parse("<resources><string name=\"maps_api_key\">$value</string></resources>")
private fun value(doc: org.w3c.dom.Document, index: Int = 0) =
    (doc.getElementsByTagName("meta-data").item(index) as Element).getAttributeNS(NS, "value")
fun main() {
    val original = manifest()
    val source = resources()
    check(MapsManifestPolicy.preserve(original, source))
    check(value(original) == FAKE)
    check(value(original, 1) == "unchanged")
    check(source.documentElement.textContent == FAKE)
    check(!MapsManifestPolicy.preserve(original, source))
    check(!MapsManifestPolicy.preserve(manifest(pkg = "other"), source))
    check(!MapsManifestPolicy.preserve(manifest(OTHER), source))
    check(!MapsManifestPolicy.preserve(manifest(META + META), source))
    check(!MapsManifestPolicy.preserve(manifest(META.replace("android:value", "android:resource")), source))
    check(!MapsManifestPolicy.preserve(manifest(), resources("invalid")))
    check(!MapsManifestPolicy.preserve(manifest(), parse("<resources/>")))
    check(!MapsManifestPolicy.preserve(manifest(), parse("<resources><string name=\"maps_api_key\">$FAKE</string><string name=\"maps_api_key\">$FAKE</string></resources>")))
    val otherRef = manifest(META.replace("maps_api_key", "different"))
    check(!MapsManifestPolicy.preserve(otherRef, source))
    check(value(otherRef) == "@string/different")
    println("Maps configuration policy: 14 checks passed")
}
