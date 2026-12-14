# Maps recovery candidate — issue #1

Original APKM 18.44.0 / 280180440 / ARM64 has SHA-256 d433a0655859ad21a3cdd37d34ccfc6a52541c5b4a01733a3453b41897d83c04. Its application manifest contains com.google.android.geo.API_KEY as a resource reference. Google Maps MapView is present in DEX. No original API key value is recorded here.

The stock app works on a tester's device; patched address map is blank even with location enabled. Delivery map also reported missing on another device. These observations do not establish the exact cause without logs or controlled tests.

## Candidate

- Maps diagnostic control: select only this patch to isolate repackaging/signing without feature hooks.
- Restore maps with your own API key: selected by default, changes only the exact application-level Maps metadata value. Supply an authorized key from your own Google Cloud project. Blank or unset leaves the original key untouched and patching can proceed. Both new patches are selected by default; deselect the other 15 patches for diagnostic-only testing.
- Earlier history-sync isolation: background sync only while HomeActivity is resumed.

## Key configuration

Follow https://developers.google.com/maps/documentation/android-sdk/get-api-key. Enable Maps SDK for Android, configure billing and restrict the key to the patched package (com.grofers.customerapp) and the SHA-1 certificate of the actual Morphe-signed APK. Restrict the API to Maps SDK for Android. Do not publish the key or a patched APK with your key. Billing charges may apply; set quotas and billing alerts. The key is embedded in the patched APK and is not a secret against APK inspection. Never use third-party keys or share your signing private key. No key is bundled here.

## Test matrix

1. Original app: address map with location enabled.
2. Diagnostic control only: same screen and manually selected locality. Use the same Morphe keystore for every patched test.
3. Own Maps key patch only: repeat.
4. Own Maps key plus all existing 14 patches: repeat and check app navigation, cart, Insights and order history.
5. Delivery tracking: volunteer test on a real existing order; do not place an order solely for this test.

If blank, capture only redacted Google Maps Android API logcat lines (Authorization failure, API not enabled, network error, etc.). Do not publish API keys, addresses, coordinates, phone numbers, order IDs, tokens or full logs.

If the authorized key works in case 3 but fails in case 4, bisect the feature patches. If both fail, inspect actual patched manifest/resource integrity and Maps initialization; this candidate does not change server-side order tracking, replace the map SDK, or bypass authorization.

Candidate only: no stable release or issue closure until validated.
