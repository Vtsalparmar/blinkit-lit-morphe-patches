# OpenStreetMap test candidate — issue #1

Blinkit 18.44.0 / 280180440 ARM64-v8a APKM, SHA-256 d433a0655859ad21a3cdd37d34ccfc6a52541c5b4a01733a3453b41897d83c04. Original maps work; patched address maps remain blank despite location permission and GPS. Tracking maps also reported missing. Certificate restriction remains a hypothesis, not confirmed by logcat.

## Implementation

A default-enabled, zero-option **Fix maps** patch replaces the previous unsuccessful manifest-only patch. It attaches a passive MapLibre GL JS 5.24.1 WebView to the verified BMapView.T0 and CrystalMapFragment.a map-ready callbacks. AddressMapView uses BMapView. The second candidate additionally covers the separate legacy MapFragment, which owns MapView b2 and GoogleMap T1. In the original DEX, the shared gms/e.a callback stores v6 into v5.T1 at code unit 203; the hook is guarded by the exact field and operands. MapFragment.Z2 has a single return and creates b2 before registering that callback; a second hook observes delayed initialization. Both hooks are deduplicated by native MapView and map identity. The renderer uses OpenFreeMap Liberty vector tiles. It uses the existing native camera and projection to align the map, leaving Blinkit touch dispatch, address callbacks and order data intact. Generic markers and routes are derived from current native model fields; no coordinates, routes or successful selection callbacks are fabricated.

This is a hybrid basemap adapter, **not** a complete replacement of the Google Maps SDK. If Google's native map-ready callback, projection, camera-idle callback or Blinkit's geocoding is blocked, the adapter cannot fix those failures. The overlay remains transparent if the native camera or independent renderer is unavailable. Tilted camera modes are not supported. Tracking marker icons and some overlays are not yet reproduced; route and marker positions require real device verification. No original Maps key is altered or bundled, and no custom key option is exposed.

MapLibre assets are bundled locally at build time (run `bash scripts/prepare-osm-assets.sh` before Gradle). The WebView allows only the local synthetic origin and HTTPS tile requests to tiles.openfreemap.org. No native JS bridge, location permissions, order identifiers or direct address API requests are added. Tile requests reveal the viewed area and IP to OpenFreeMap and its CDN; use is subject to https://openfreemap.org/tos/ and https://openfreemap.org/privacy/. The map displays OpenStreetMap contributor, OpenMapTiles and OpenFreeMap attribution. No offline downloads or prefetch jobs. The public service has no availability guarantee. MapLibre licensing is included in the bundle; see https://github.com/maplibre/maplibre-gl-js. Architecture research: https://github.com/ihatenodejs/aidans-patches (different application, no source copied).

## Third candidate: interactive address camera

The tester confirmed the second candidate renders OSM tiles, but its camera remains at a world view, ignores search and cannot pan. The renderer previously used passive touch dispatch and polled the frozen Google camera.

In original DEX, MapFragment.m4 resolves the stored address (Q1) or the existing app location and calls i4(LatLng,float). GPS callback k.e also calls i4. MapFragment.b4 returns the Google CameraPosition, used by d4 for the current pin. The native listener h.b handles movement UI; h.c obtains d4 and invokes SaveAddressViewModel.Wz, the original address lookup. The third candidate captures genuine i4 targets, uses an interactive MapLibre camera on this legacy address screen, returns its selected CameraPosition through b4, and delegates settled-pin lookup to h.c. Native projection is still used to align the fixed pin with the sheet padding. Native R1 locked-address behaviour is preserved. Z3 confirmation is gated on a settled visible pin and matching stored Q1 coordinates; this is an additional safeguard, not a replacement for backend address validation. No synthetic coordinates or lookup success are supplied. Search results still come from Blinkit's existing search flow, and the native backend must accept the address. Other map screens retain the passive adapter. Delivery tracking is not yet device-tested.

## Test-only failure indicators

After ten seconds without visible tiles, the attached map may display a small non-sensitive diagnostic: OSM-01 (local document not loaded), OSM-02 (native camera or projection unavailable), OSM-03 (JavaScript renderer unavailable), OSM-04 (renderer initialized but not ready to display). These identify stages, not definitive underlying causes. If no indicator or attribution appears, the renderer may not have attached. No coordinates or credentials are logged by this diagnostic.

## Device validation

1. Open address selection on original and patched app, choose a known locality, confirm roads and labels appear; test panning and pin alignment at several zooms and with the bottom sheet open. Do not save an address unless the selected coordinate matches.
2. Confirm real address lookup, pin location loading and existing app validation; test GPS and search.
3. Open existing order tracking (no test purchase required), confirm rider position and actual route updates, map expansion and re-entry. Generic marker styling is intentional for this candidate.
4. Navigate away and back; check memory, crash logs and rendering with slow/no connection. If still blank, capture redacted VtsalOsmMap and Google Maps Android API logcat. Never share exact addresses, coordinates, order IDs, API keys or full unredacted logs.

No stable release or issue closure until device tests pass.
