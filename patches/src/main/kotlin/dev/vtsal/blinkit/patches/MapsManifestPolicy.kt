package dev.vtsal.blinkit.patches

import org.w3c.dom.Document
import org.w3c.dom.Element

internal object MapsManifestPolicy {
    private const val NS = "http://schemas.android.com/apk/res/android"
    private const val PKG = "com.grofers.customerapp"
    private const val MAPS_KEY = "com.google.android.geo.API_KEY"
    private const val LEGACY_KEY = "com.google.android.maps.v2.API_KEY"

    fun entry(manifest: Document): Element {
        check(manifest.documentElement.tagName == "manifest" &&
            manifest.documentElement.getAttribute("package") == PKG) { "Unexpected Blinkit manifest" }
        val apps = manifest.getElementsByTagName("application")
        check(apps.length == 1) { "Expected one application" }
        val children = apps.item(0).childNodes
        val keys = (0 until children.length).mapNotNull { children.item(it) as? Element }
            .filter { it.tagName == "meta-data" &&
                it.getAttributeNS(NS, "name") in setOf(MAPS_KEY, LEGACY_KEY) }
        check(keys.size == 1 && keys[0].getAttributeNS(NS, "name") == MAPS_KEY &&
            keys[0].hasAttributeNS(NS, "value") && !keys[0].hasAttributeNS(NS, "resource")) {
            "Unexpected Google Maps manifest declaration"
        }
        return keys.single()
    }

    fun replace(manifest: Document, supplied: String?) {
        val key = supplied?.trim().orEmpty()
        if (key.isEmpty()) return
        require(key.length in 20..128 && key.all {
            it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '-'
        }) { "Enter a valid Maps SDK for Android API key from your own Google Cloud project" }
        // Replace only this metadata value; leave the original string resource
        // and every other Google, location, navigation and order setting intact.
        entry(manifest).setAttributeNS(NS, "android:value", key)
    }
}
