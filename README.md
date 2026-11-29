<p align="center"><img src="docs/logo.png" alt="WorldSummits logo" width="220"></p>

<h1 align="center">WorldSummits for Android</h1>

<p align="center"><b>Your mountain GPS</b>: augmented reality summit viewer, route recorder and offline maps.</p>

<p align="center">
  <img src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/language-Java-ED8B00?logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/downloads-500%2C000%2B-1f6fb2" alt="500,000+ downloads">
  <img src="https://img.shields.io/badge/active%20users-5%2C000-1f6fb2" alt="5,000 active users">
  <img src="https://img.shields.io/badge/license-Apache%202.0-blue" alt="Apache 2.0">
</p>

<p align="center"><img src="docs/banner.png" alt="WorldSummits augmented reality viewer" width="640"></p>

Android app of WorldSummits, a mountain social network and app that ran from 2013 to 2026 and reached more than
500,000 downloads and 5,000 active users. Designed and developed by Ricardo Valles. See also the [iOS app](https://github.com/ricardovb/worldsummits-ios).

## Features

- **Augmented reality viewer:** point the camera at the mountains to see the name, height and distance of each summit.
- **Route recorder:** distance, speed, elevation gain, altitude profile and map while you walk.
- **Offline maps** from several providers, including OpenStreetMap and Spanish SIGPAC.
- **Community:** publish routes, ascents and photos; search summits, routes, huts and bivouacs.
- **Location sharing** and route import.
- Localized resources for Catalan, German, Spanish, French, Italian and Portuguese, besides the default.

## Screenshots

<p align="center">
  <img src="docs/screen-menu.png" alt="Main menu" width="200">
  <img src="docs/screen-map.png" alt="Map with summits, routes and points of interest" width="200">
  <img src="docs/screen-tracker.png" alt="Route tracker" width="200">
</p>

<p align="center">
  <img src="docs/screen-viewer.png" alt="Summit viewer" width="200">
  <img src="docs/screen-routes.png" alt="Following trails and routes" width="200">
  <img src="docs/screen-fog.png" alt="Navigating in fog" width="200">
</p>

<p align="center">
  <img src="docs/on-duty.png" alt="Captures taken with the app in snowy mountains" width="360">
</p>

## Under the hood

Java, Android SDK, GPS, barometer and orientation sensors, camera, Google Maps, a custom offline map
engine, SOAP web services (ksoap2), in-app billing, AdMob, ButterKnife and Dexter.

## Original promotional material (Spanish)

<p align="center">
  <img src="docs/features-es.png" alt="WorldSummits features" width="617">
</p>

## Project status

This is a historical, unmaintained codebase.

**The WorldSummits server is closed**, so every online feature (accounts, sync, uploads) no longer works.

## Not included

- The summit database (`app/src/main/res/raw/summits_*.xml`): it came from third-party sources.
  Without it the app shows no bundled summits.
- Federacion Madrilena de Montanismo (FMM) artwork, replaced by blank images.
- Keys and service configuration.

## Building

The project targets Android SDK 28 and has not been build-tested since this export. You need:

1. `app/google-services.json` from your own Google/Firebase project.
2. A Google Maps API key in `app/src/main/AndroidManifest.xml` (`YOUR_GOOGLE_MAPS_API_KEY`).
3. Optionally, your own values in `Consts.java` for `ADS_KEY` and `Billing_base64EncodedPublicKey`.

## License

Apache License 2.0, see `LICENSE`. Third-party code and libraries keep their own licenses and notices.
The license does not cover the WorldSummits name, logo and images in `docs/`, nor third-party names, logos or map services.
