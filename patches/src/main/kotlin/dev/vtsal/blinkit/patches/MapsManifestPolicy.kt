package dev.vtsal.blinkit.patches

import org.w3c.dom.Document
import org.w3c.dom.Element

internal object MapsManifestPolicy {
    private const val NS = "http://schemas.android.com/apk/res/android"
    private const val PKG = "com.grofers.customerapp"
    private const val MAPS_KEY = "com.google.android.geo.API_KEY"
    private const val LEGACY_KEY = "com.google.android.maps.v2.API_KEY"
    private const val RESOURCE_NAME = "maps_api_key"

    private fun directChildren(element: Element): List<Element> =
        (0 until element.childNodes.length).mapNotNull { element.childNodes.item(it) as? Element }

    fun preserve(manifest: Document, resources: Document): Boolean {
        if (manifest.documentElement.tagName != "manifest" ||
            manifest.documentElement.getAttribute("package") != PKG) return false
        val app = directChildren(manifest.documentElement).filter { it.tagName == "application" }.singleOrNull() ?: return false
        val declarations = directChildren(app).filter { it.tagName == "meta-data" &&
            it.getAttributeNS(NS, "name") in setOf(MAPS_KEY, LEGACY_KEY) }
        val entry = declarations.singleOrNull() ?: return false
        if (entry.getAttributeNS(NS, "name") != MAPS_KEY ||
            entry.hasAttributeNS(NS, "resource") ||
            entry.getAttributeNS(NS, "value") != "@string/" + RESOURCE_NAME) return false
        if (resources.documentElement.tagName != "resources") return false
        val source = directChildren(resources.documentElement).filter {
            it.tagName == "string" && it.getAttribute("name") == RESOURCE_NAME
        }.singleOrNull() ?: return false
        if (directChildren(source).isNotEmpty()) return false
        val original = source.textContent
        // Avoid modifying unexpected formats. Never log the value.
        if (original.length != 39 || !original.startsWith("AIza") ||
            !original.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '-' }) return false
        entry.setAttributeNS(NS, "android:value", original)
        return true
    }
}
