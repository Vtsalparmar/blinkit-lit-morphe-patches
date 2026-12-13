<div align="center">

<img src=".github/assets/project-banner.svg" alt="vts:) patches — Blinkit, refined." width="960">

# Blinkit Community Patches

**More insight. More control. The same familiar shopping experience.**

Independent, open-source patches for Blinkit, built for Morphe.

<a href="https://morphe.software/add-source?github=Vtsalparmar/blinkit-morphe-patches&amp;app=com.grofers.customerapp"><img src=".github/assets/add-to-morphe.svg" width="204" alt="Add to Morphe"></a>
<a href="https://github.com/Vtsalparmar/blinkit-morphe-patches/releases/latest"><img src=".github/assets/download-release.svg" width="204" alt="Download latest patches"></a>
<a href="https://t.me/vtspatches"><img src=".github/assets/join-telegram.svg" width="204" alt="Join Telegram for support and test builds"></a>

[Features](#features) · [Installation](#installation) · [Compatibility](#compatibility) · [All patches](#patches) · [Support](#support)

</div>

> [!IMPORTANT]
> **Support & Bug Reports — [Join us on Telegram](https://t.me/vtspatches)**
>
> Please contact us on Telegram first if you experience a bug, want to request a feature or would like to test an upcoming fix. We can troubleshoot together and share test patch bundles before public releases.

## Features

<table>
<tr>
<td width="50%" valign="top">

### Shopping insights

See spending totals, order trends, shopping habits and an interactive calendar using available order history.

</td>
<td width="50%" valign="top">

### Live cart value

Keep your product subtotal visible on the View cart button, with a soft animated glow.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### Make it yours

Choose launcher icons, follow your device theme and manage supported features directly in Patches Settings.

</td>
<td width="50%" valign="top">

### A cleaner experience

Access grocery order history from Order Again, hide the District shortcut and reduce selected interruptions and analytics.

</td>
</tr>
</table>

### Your app. Your style.

<div align="center">

| Midnight Gold | Grocery Classic | Rose Minimal | Festive Glow |
| :---: | :---: | :---: | :---: |
| <img src="patches/src/main/resources/blinkit/icons/midnight.webp" width="112" alt="Midnight Gold"> | <img src="patches/src/main/resources/blinkit/icons/grocery.webp" width="112" alt="Grocery Classic"> | <img src="patches/src/main/resources/blinkit/icons/rose.webp" width="112" alt="Rose Minimal"> | <img src="patches/src/main/resources/blinkit/icons/festive.webp" width="112" alt="Festive Glow"> |

Choose a design in **Profile → Patches Settings**, without repatching.

The original Blinkit icon remains the default. Stock icon choices are also available.

</div>

## Installation

**Already using Morphe?** Tap the button below to add the patch source.

<a href="https://morphe.software/add-source?github=Vtsalparmar/blinkit-morphe-patches&amp;app=com.grofers.customerapp"><img src=".github/assets/add-to-morphe.svg" width="204" alt="Add to Morphe"></a>

| Step | What to do |
| :---: | :--- |
| **01** | Install [Morphe Manager](https://github.com/MorpheApp/morphe-manager/releases). |
| **02** | Add this repository under **Sources**, using the button above or the source URL below. |
| **03** | Select Blinkit and provide your own original supported ARM64-v8a APKM. |
| **04** | Choose your patches, then patch and install. All patches in the current release are selected by default. |
| **05** | Open Blinkit → **Profile → Patches Settings** to manage supported controls. |

<details>
<summary><b>Manual source setup</b></summary>

Copy this repository URL into Morphe Manager → Sources:

```text
https://github.com/Vtsalparmar/blinkit-morphe-patches
```

Alternatively, download the `.mpp` file from [Releases](https://github.com/Vtsalparmar/blinkit-morphe-patches/releases) and import it as a local patch source. The MPP is not an installable APK.

</details>

> [!NOTE]
> Android may require uninstalling an existing differently signed Blinkit installation. Back up important local data before doing so. Never install APKs from untrusted sources.

## Compatibility

| Requirement | Supported target |
| :--- | :--- |
| Patch release | [v0.0.4](https://github.com/Vtsalparmar/blinkit-morphe-patches/releases/tag/v0.0.4) |
| Blinkit version | `18.44.0` |
| Build number | `280180440` |
| APK type | APKM · ARM64-v8a |
| Package | `com.grofers.customerapp` |
| Tested tools | Morphe Manager 2.10.2 · Patcher 2.8.2 |

This exact Blinkit build has been device-tested and is marked supported. Other builds and architectures have not been validated. See [device testing notes](docs/device-tests.md) for coverage and limitations.

## Patches

<!-- PATCHES_START -->
> **[v0.0.4](https://github.com/Vtsalparmar/blinkit-morphe-patches/releases/tag/v0.0.4)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**14 patches** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Blinkit**](PATCHES.md#blinkit-comgroferscustomerapp) | 14 | `18.44.0` | [`com.grofers.customerapp`](https://play.google.com/store/apps/details?id=com.grofers.customerapp) |
<!-- PATCHES_END -->

[**Browse the complete patch list →**](PATCHES.md)

<details>
<summary><b>Feature notes and limitations</b></summary>

- Insights replaces District while enabled. Spending insights use available order history.
- Live cart value shows the product subtotal, excluding checkout charges.
- Privacy patches reduce selected AppsFlyer analytics; they do not block all tracking.
- Refresh rate depends on your Android device.
- Runtime icon switching requires Android 13 or later.

</details>

## Support

**The community is on Telegram.** Join for bug reports, direct help, feature requests and test patch bundles.

<a href="https://t.me/vtspatches"><img src=".github/assets/join-telegram.svg" width="204" alt="Join Telegram"></a>

When reporting a bug, include the Blinkit version, Morphe version, patch release, selected patches, device and Android version. Screenshots and redacted logs help us reproduce the problem. Never share order details, addresses, credentials or other sensitive information.

[GitHub Issues](https://github.com/Vtsalparmar/blinkit-morphe-patches/issues) remains available for optional public bug tracking.

## Project resources

| Resource | Description |
| :--- | :--- |
| [Releases](https://github.com/Vtsalparmar/blinkit-morphe-patches/releases) | Download published patch bundles |
| [Patch reference](PATCHES.md) | Every patch and its description |
| [Release notes](docs/releases/0.0.4.md) | Current release details |
| [Device testing](docs/device-tests.md) | Validation coverage and known limitations |

<details>
<summary><b>Build from source</b></summary>

Use JDK 21 and the Gradle wrapper. Follow the [Morphe development setup guide](https://github.com/MorpheApp/morphe-documentation/blob/main/docs/morphe-development/1_setup.md) for package registry access.

```sh
./gradlew :patches:buildAndroid
```

The bundle is generated in `patches/build/libs/`. Release metadata and the patch reference are generated by the release workflow.

</details>

## License

Released under the [GNU GPL v3](LICENSE). See [NOTICE](NOTICE) for upstream attribution and naming restrictions.

---

<div align="center">

**vts:) patches**

<sub>Independent community project compatible with Morphe. Not affiliated with, endorsed by, or maintained by Blinkit or the Morphe project. No original or prepatched APKs are distributed here.</sub>

[Telegram](https://t.me/vtspatches) · [Releases](https://github.com/Vtsalparmar/blinkit-morphe-patches/releases) · [Back to top](#blinkit-community-patches)

</div>
