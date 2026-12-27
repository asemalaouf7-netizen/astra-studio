# Astra Studio

**A customizable, offline Android home screen.**  
Created by **Asem Alaouf | عاصم العوف**

Astra Studio is an independent launcher designed for a personal, uncluttered desktop. The current version is a **preview**, not a production or Play Store release.

## See Astra Studio in action

[<img src="docs/media/launch-preview.jpg" width="300" alt="Astra Studio launch demo with real device screenshots">](https://github.com/asemalaouf7-netizen/astra-studio/releases/download/v0.6.1/Astra-Studio-Launch.mp4)

[Watch or download the 22-second launch video](https://github.com/asemalaouf7-netizen/astra-studio/releases/download/v0.6.1/Astra-Studio-Launch.mp4) · recorded on a real Android device running the 0.6 preview, with private widget details obscured.

If you find Astra Studio useful, consider starring the repository and sharing feedback.

## Make your home your own

- Arrange app shortcuts manually, move them across desktop pages, and organize them into folders.
- Open a separate searchable app drawer and keep favorite apps within reach in the dock.
- Preview four coordinated visual identities: Obsidian, Jade, Glacier and Champagne. Apply one without rearranging your desktop.
- Personalize icon size, styling, labels, grid density, background and clock treatments.
- Select original procedural wallpapers or an image through Android's document picker. The launcher does not change your system wallpaper.
- Use built-in clock widgets or Android's native app-widget picker and system-mediated consent.
- Export or import appearance, shortcut positions, folders and favorites using a local JSON file. Photos and native widget IDs are deliberately excluded.
- English and Arabic interface options.

## Preview 0.6.1

- Android 8.0 or later (API 26+); package `com.astra.studio`.
- If you already have Astra Studio 0.6, install 0.6.1 over it without uninstalling. Both use the same signing certificate.
- The older **Astra Launcher** (`com.astra.launcher`) is a separate application. It can remain installed, but its layout is not automatically migrated into Studio.

### Install

1. Obtain the signed `Astra-Studio-v0.6.1-preview.apk` from the project owner or Releases page, if available. Compare its SHA-256 with `SHA256SUMS.txt`.
2. Open the APK on your Android device. Android may request permission for that specific source to install apps. Keep device security enabled.
3. Open **Astra Studio**. To use it as your Home app, follow its system Home chooser or Android Settings → Apps → Default apps → Home app.
4. To go back, choose your previous Home app in the same system settings. Switching launchers does not erase other apps.

### Privacy and permissions

- No ads, internet permission, analytics provider, subscription, root, accessibility service or broad storage access.
- App icons and app shortcuts are loaded locally. App-widget hosting uses Android's native approval flow. Photo selection and JSON backup use system file pickers.
- Import is an explicit replacement of Studio's layout and appearance. Remove existing desktop widgets before importing. Your photos and native widget IDs are not transferred. Export a backup first if you want to preserve your current Studio layout.

## Build from source

Requirements: 64-bit Linux, a Java 21 runtime, Bash, curl, unzip, zip, Python 3 and standard core utilities. The included bootstrap script downloads Android platform 35, build-tools 35 and Eclipse ECJ 3.38.0 from their official repositories and checks expected hashes. These are build-time dependencies only; no paid runtime service is needed.

```sh
bash bootstrap.sh
ASTRA_UNSIGNED=1 bash build.sh
bash test.sh
```

The unsigned build is for source review only. It will be produced at `build/aligned.apk`; it cannot be installed as the official preview.

For an independently signed local test build, use your own encrypted keystore with alias `astra-studio`, and a protected password file. Pass `ASTRA_KEYSTORE` and `ASTRA_KEYPASS_FILE` to `build.sh`. Do not commit credentials. A local test build signed by a different certificate cannot update the official app. Use a disposable test device/profile, and never uninstall a user's existing launcher to install an incompatible build.

The owner signs releases separately. Official signing material is not contained in the repository.

## Validation status

- Android resource linking, Java compilation, DEX generation, APK alignment and signature verification passed.
- 49,964 pure Java assertions across configuration, desktop positions, widget layout, folders/gesture policy and theme presets passed.
- Additional static source/manifest checks passed, including the creator credit.
- **Runtime verification is still pending:** the available software-only cloud emulator did not complete boot. Native widget picker/configuration, actual wallpaper appearance, upgrades and gesture flows require real-device or emulator QA. Earlier private device feedback is not a comprehensive compatibility test. No screenshots or runtime claims are fabricated.

## License

The original Astra Studio source and project documentation are released under the [MIT License](LICENSE), copyright 2026 Asem Alaouf. Android, ECJ and other third-party build tools remain subject to their own terms. See [Dependencies](DEPENDENCIES.md).

Please read [Contribution guidance](CONTRIBUTING.md) before submitting a report or patch.
