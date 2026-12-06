# Vitamins & Minerals

An offline Android reference for vitamins, minerals, food composition and selected pharmacy products.

**Version 0.24.1 · Android 8.0+ · One universal APK · English / Russian**

[Download APK](https://github.com/vaulthunt3r/Vitamins-Minerals/releases/download/v0.24.1/vitamins-minerals-0.24.1.apk) · [Latest release](https://github.com/vaulthunt3r/Vitamins-Minerals/releases/latest)

## Video presentation

[![Watch the Vitamins & Minerals presentation](media/presentation/poster.png)](https://github.com/vaulthunt3r/Vitamins-Minerals/releases/download/v0.24.1/vitamins-minerals-0.24.1-presentation.mp4)

**66 seconds · 1920 × 1080 · English text · Russian subtitles · No audio.**

[Watch or download MP4](https://github.com/vaulthunt3r/Vitamins-Minerals/releases/download/v0.24.1/vitamins-minerals-0.24.1-presentation.mp4) · [Video project](media/presentation/project/README.md) · [Russian subtitles](media/presentation/subtitles-ru.srt)

## Features

- 29 nutrient profiles with functions, intake references, food sources, deficiency context and interactions.
- 59 symptom entries with reference explanations and links to relevant nutrients.
- 131 foods with a portion calculator and source data from USDA SR Legacy.
- 45 pharmacy examples, filtered by Germany, Poland, Ukraine, Belarus or Russia.
- English by default, a complete Russian translation, and light and dark themes. Language and appearance are saved locally.
- All reference content is bundled. The app requests no Android permissions and works without a connection. External source links open in your browser.

<p>
  <img src="docs/images/reference-light.png" alt="English nutrient catalog in the light theme" width="260">
  <img src="docs/images/product-dark.png" alt="A pharmacy product with composition and source link in the dark theme" width="260">
</p>

This is an educational reference, not a diagnosis or an individual treatment plan. Quantities in product descriptions are label contents, not prescribed doses. Pharmacy entries are dated examples and do not guarantee stock. Source links and review dates are shown in the app.

## Install

1. Open this repository's **Releases** page and select **v0.24.1**.
2. Download **`vitamins-minerals-0.24.1.apk`**. This is the only application APK; no processor, language or theme variant is needed.
3. Open the file on an Android 8.0 / API 26 or newer device and, if prompted, allow installation from the app used to open it.
4. Use the side menu → **Settings** to choose English / Russian and Light / Dark.

The APK is 414,639 bytes. Its SHA-256 is:

```text
345991ec9a8e199a565d5f73f3013dea7b67a45b0001d84f37e4b9d214eb11b1
```

The release also includes `SHA256SUMS.txt` for the APK, source ZIP and video assets. On Windows, compare it with `Get-FileHash .\vitamins-minerals-0.24.1.apk -Algorithm SHA256`.

The application ID is `org.vitamins.guide`. It can coexist with the earlier `ru.vitamins.guide` app; settings from that app are not imported. The supplied APK uses the project's development signing identity. A locally rebuilt APK with a different signing key cannot update it in place; uninstalling an existing installation removes its local settings.

## Version 0.24.1

Five product entries have been restored with Russian sources and checked formulations: Magnerot, 9 Months Folic Acid, Solgar Calcium-Magnesium with Vitamin D3, Doppelherz Magnesium + B Vitamins, and Doppelherz Coenzyme Q10 + Magnesium + Potassium. The previous 40 entries are retained, bringing the total to 45.

See the [release description](docs/releases/0.24.1.md) for changes and validation results.

## Build on Windows

Use **PowerShell 7**, **JDK 17**, **Node.js 18+**, Android SDK **platform 35** and **build-tools 35.0.0**. Python 3 is needed only for source packaging and optional authoring tools. Once these tools are installed, the PowerShell build does not download dependencies or content.

From the repository root:

```powershell
./scripts/build.ps1 -Sdk 'D:/Android/sdk' -Jdk 'D:/Java/jdk-17' -Test
./scripts/verify-apk.ps1
```

Replace the example paths with your own. You can instead set `ANDROID_HOME` and `JAVA_HOME`, or create an ignored `local-build.json` with `sdk` and `jdk` fields.

The build generates Russian and English assets, rejects missing translations, compiles the Java application and creates `artifacts/vitamins-minerals-0.24.1.apk`. It also runs unit/content checks and builds a separate **instrumentation APK for developers**, which is not a release download.

The script creates `build/debug.keystore` if absent. Keep your signing key private and retain it for future builds that must update your own installation. Keys and local configuration are excluded from the repository and source ZIP. The same source does not produce a byte-identical signed APK when a different key or toolchain is used. See [Android app signing](https://developer.android.com/studio/publish/app-signing).

Android Studio / Gradle project files are included, but there is no Gradle wrapper. The PowerShell command above is the validated build path.

## Validation

`build.ps1 -Test` checks the catalog, calculations, content and translation parity. `verify-apk.ps1` checks the APK signature, application ID, SDK/version metadata, absence of requested permissions and native libraries, and all bundled JSON assets against the source tree.

For UI checks, install Android Emulator, platform-tools and the Android 35 **default x86_64** system image. The tested setup uses hardware virtualization. The scripts use a dedicated AVD named `Vitamins_API35` on port 5580:

```powershell
./scripts/start-emulator.ps1 -Sdk 'D:/Android/sdk'
# Wait until Android has finished booting.
./scripts/check-public.ps1
```

This installs the application and instrumentation APKs and checks both languages and themes, restored products, rotation, process restart, search and food calculations with normal and 150% font sizes. It enables airplane mode and changes settings on the dedicated emulator. Reports are saved under `artifacts/android-0.24.1/`.

Additional developer checks are `scripts/check-device.ps1` for the extended regression and `scripts/check-layout.ps1` for layout checks. Run the former before the latter.

The supplied 0.24.1 APK passed 129 unit assertions, content/localization checks and 2,435 native assertions on an offline Android 15 emulator. Physical-device testing has not been performed. The extended regression last passed on 0.24.0; it was not repeated for the five-card content update. The emulator's system navigation buttons remain gray in dark mode even though the app requests light icons.

## Source layout

| Path | Contents |
| --- | --- |
| `app/` | Java UI, resources and bundled reference assets |
| `scripts/` | Content generation, build, verification and packaging |
| `translations/en.json` | English translations of complete Russian source strings |
| `data/foods/` | Retained USDA records, selection and attribution |
| `tests/` | Unit, content and Android instrumentation checks |
| `docs/` | Screenshots, release description and publication instructions |
| `media/presentation/` | Video poster, Russian subtitles, storyboard, renderer and screenshot assets |

After editing content, run `build.ps1 -Test` to regenerate assets and check both languages. Automated parity checks compare identifiers, structure, numeric values, quantities in prose, source URLs and review dates; they do not replace a medical or editorial review.

## Sources and license

Reference citations are bundled in the app. Food provenance and USDA attribution are documented in [data/foods/README.md](data/foods/README.md).

No license has been selected for the application code, and no `LICENSE` file is included. Food-data attribution does not define the license of the application or third-party source material.

For maintainers: [prepare the GitHub release](docs/PUBLISHING.md).

## По-русски

Офлайн-справочник для Android 8.0+: 29 нутриентов, 59 записей о симптомах, 131 продукт питания с расчётом порции и 45 аптечных примеров. Полный русский язык и светлая/тёмная темы доступны в боковом меню → **Settings / Настройки**. Данные входят в приложение; ссылки на источники открываются во внешнем браузере.

В разделе **Releases → v0.24.1** нужен только **`vitamins-minerals-0.24.1.apk`** — универсальная сборка для поддерживаемых устройств. Исходники находятся в отдельном ZIP. Перед установкой можно сверить SHA-256 по файлу `SHA256SUMS.txt`.

Версия 0.24.1 возвращает пять препаратов и БАДов с российскими источниками; прежние 40 карточек сохранены. Составы и источники сверены 5 декабря 2026 года. Подробности — в [описании релиза](docs/releases/0.24.1.md).

Справочник не ставит диагноз и не назначает лечение. Количество вещества в таблетке не является индивидуальной дозой, а аптечная карточка не подтверждает наличие товара. Проверки пройдены на Android-эмуляторе; физический телефон не тестировался. APK подписан ключом разработки. Лицензия на исходный код пока не выбрана.
