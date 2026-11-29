# WorldSummits for Android

Android app of WorldSummits, a mountain social network and app that ran from 2013 to 2026.
It is published as a historical, unmaintained codebase.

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
The license does not cover third-party names, logos or map services.
