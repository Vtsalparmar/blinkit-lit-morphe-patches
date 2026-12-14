# Maps compatibility candidate — issue #1

The original Blinkit 18.44.0 (build 280180440) APKM has SHA-256 d433a0655859ad21a3cdd37d34ccfc6a52541c5b4a01733a3453b41897d83c04. The manifest declares com.google.android.geo.API_KEY as a reference to the default string maps_api_key. Internet and coarse/fine location permissions are present. Google Maps SDK is present. No original key value is recorded here.

Stock maps work on the tester's device. Patched address maps remain blank with location permission and GPS enabled. Another tester reported blank delivery tracking. The cause has not been isolated.

## Candidate

- Preserve map configuration: enabled by default, no user options. Resolve the original default string into the existing Maps manifest metadata, avoiding resource-reference dependence for the SDK. The original key is neither changed nor bundled in source; it remains subject to Google authorization. Unexpected resource or manifest formats are left unchanged.
- Earlier history-sync isolation: background sync only while HomeActivity is resumed.
- Removed the custom key and diagnostic-control patches from this candidate.

This is a local resource compatibility mitigation, not a confirmed repair of Maps authorization. The Maps SDK may reject a re-signed app because of the package and certificate restrictions configured by the API project owner. A patch does not change those server-side restrictions.

## Verification

Compare original and candidate using the same device/network/location. If still blank, a redacted logcat error from Google Maps Android API and the actual patched manifest/resource comparison are required before further changes. Never publish a key, signing private key, location, order details, tokens, or full unredacted logs. Google troubleshooting: https://developers.google.com/maps/faq

An independent map renderer with a licensed tile service is a possible separate engineering project, not part of this candidate. It must preserve camera, marker and address selection callbacks, and delivery tracking behaviour. Do not use third-party credentials.

Candidate only; no stable release or issue closure until validated.
