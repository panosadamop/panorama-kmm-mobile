# CHANGES — build log

A chronological record of everything created while building the app, and the reasoning
behind the key decisions. Newest entries at the top.

---

## 2026-12-31 — 1.1.1: offline crash fix, "no internet" message, lint clean

- **Crash with no connection (fixed).** `HomeScreenModel.fetch()` started `async {}`
  children directly in `screenModelScope`. Offline, `getHomeLatest` threw
  `UnknownHostException`. `runCatching` caught the rethrow from `await()`, but the failed
  child had already sent the exception up to the scope, which had no handler, so the app
  crashed on launch. The children now run inside `coroutineScope {}`. Reproduced on the
  emulator before the fix and verified after it.
- **Offline message.** New `Connectivity` (ConnectivityManager on Android, NWPathMonitor on
  iOS) feeds a bottom banner on every screen ("Δεν υπάρχει σύνδεση στο διαδίκτυο") and an
  offline-specific error text. Home reloads by itself when the connection returns.
  Adds the `ACCESS_NETWORK_STATE` permission (normal permission, no prompt, no Data
  safety change).
- **Lint: 0 errors.** `MissingPermission` on `notify()` now checks `POST_NOTIFICATIONS`
  first. `onNewToken` subscribes to the topic again. Uses androidx `ExifInterface`.
  Removed a redundant activity label and an unused color. What's left is "newer version
  available" warnings, some deliberately pinned (see `libs.versions.toml`), plus RootEncoder's
  own trust manager.
- Version **1.1.1** (Android versionCode 3, iOS build 4).

---

## 2026-10-26 — Play release build 1.1.0 (versionCode 2)

- **New upload key** `upload-keystore-2026-10.jks` (alias `panorama`, RSA 2048, valid
  to 2054, SHA-256 `8A:AA:A0:05:…:32:4D`). The July `release-keystore.jks` and its
  `keystore.properties` were no longer anywhere on this machine. The password is only in
  `keystore.properties` (gitignored). Back up both. `dist/upload_certificate.pem` is
  what Play Console asks for in an upload-key reset.
- `bundleRelease` was blocked by lint `InvalidFragmentVersionForActivityResult`:
  Firebase Messaging → play-services-basement pulled `androidx.fragment` 1.1.0, which
  breaks `registerForActivityResult`. Fixed by pinning `androidx.fragment:1.8.5`.
- `dist/panorama-1.1.0-release.aab` (15 MB) is signed with the new key. Its only native lib
  (`libandroidx.graphics.path.so`, 4 ABIs) is 16 KB-aligned.

---

## 2026-10-26 — Partners plugin 1.1.0: partnership periods

- Each partner has a **start / end date** or **Χωρίς λήξη** (no end date). Statuses are
  Ενεργός / Προγραμματισμένος / Έληξε / Ανενεργός, with list filters, search, a
  warning for partnerships ending within 7 days, quick 1/3/6/12-month buttons,
  and renewal without changing the password. Upgrades in place (DB v2).
- API: `not_started` / `expired`, each with a dated message. The app shows the message
  and signs the partner out (`ContributorException.endsSession`). 13/13 tests.

---

## 2026-10-26 — Contributor backend moves to a WordPress plugin

- **New** `wordpress-integration/panorama-partners/`: WordPress admin → Συνεργάτες
  to add partners with their own passwords and roles (submit / live),
  deactivate or delete them, receive material (private "Υλικό συνεργατών" posts +
  Media Library files, or email) and set the YouTube stream key. Passwords are
  stored as HMAC-SHA256 only. Wrong attempts are throttled per IP, and uploads are
  validated by content (JPEG/PNG, MP4/M4A).
- App: `ContributorConfig.ENDPOINT_URL` → `/wp-json/panorama/v1/contributor`;
  Apps Script redirect handling removed; destination "Google Drive" → "Σύνταξη"
  (now the default); new messages for throttling and web-server 413.
- `backend/apps-script/` removed. Its deployment can be deleted in Google Apps Script.
- Verified: 10/10 `ContributorApiTest`; plugin exercised end-to-end on
  WordPress 6.8 / PHP 8.3 in Docker; `php -l` on 7.4.

---

## 2026-10-15 — 1.1.0: contributor area (uploads + YouTube live), push completion, store fixes

**Contributor area** (drawer → ΣΥΝΕΡΓΑΤΕΣ), unlocked with a per-person access code:
- `ui/screens/contributor/`: login, home, submission (title + text, camera,
  photo library, voice recording, destination Email/Google Drive) and live
  broadcast (full-screen camera, LIVE/stop, switch camera, exit confirmation).
- `data/remote/ContributorApi.kt` + `data/local/ContributorSession.kt`: talks to a
  **Google Apps Script** web app (`backend/apps-script/`, free). It checks codes,
  emails or saves to Drive, and hands the YouTube stream key only to `live`
  codes. No password or key is in the app. Handles Apps Script's POST→302→GET.
  Separate upload HTTP client with long timeouts (`createUploadHttpClient`).
- `media/` expect/actual: `rememberImagePicker`, `rememberAudioRecorder`,
  `LiveCameraPreview`. Android: TakePicture + FileProvider, Photo Picker,
  MediaRecorder, RootEncoder 2.5.9 (JitPack). iOS: UIImagePickerController,
  PHPicker, AVAudioRecorder, HaishinKit 1.9.9 via `iosApp/iosApp/LiveStreamBridge.swift`
  (Swift implements the Kotlin `IosLiveStreamBridge`, passed into `MainViewController`).
- Photos are downscaled to 2048 px JPEG and stripped of metadata (incl. GPS). Uploads are capped at 18 MB.
- **Ktor 3.0.3 → 3.1.1** so the app and RootEncoder's ktor-network agree.
  (Newer RootEncoder needs Kotlin 2.2+ or pulls in Ktor 2; see RUNNING.md §4.5.)

**Push notifications** (already FCM, now complete):
- Added the missing `wordpress-integration/push-on-publish.php` (the docs referenced it, but it wasn't in the repo).
- Tapping a notification opens the article (`post_id` → `ui/navigation/DeepLinks.kt`;
  `MainActivity` is now `singleTop` + `onNewIntent`; iOS `didReceive response`).

**Store fixes:** added the missing `iosApp/iosApp/iosApp.entitlements` (referenced
by the Xcode project, absent from the repo); `UIRequiredDeviceCapabilities` armv7 → arm64;
camera/mic/photos usage strings; privacy manifest declares contributor data;
camera/mic `uses-feature required=false`; versionCode 2 / 1.1.0 (iOS build 3);
privacy policy and App Review notes updated (also dropped a false "dark mode" claim).
Full evaluation: `STORE-READINESS.md`.

**Verified:** Android `assembleDebug` ✅; `ContributorApiTest` 5/5 ✅; backend logic
against stubbed Google services ✅; emulator walk-through of all new screens ✅.
**Not verified:** iOS compile (needs a Mac), a real upload/broadcast (needs the
deployed backend), the PHP snippet (needs the WordPress host).

---

## 2026-07-29 — AdMob fully removed

Not a re-disable — deleted outright: `ui/ads/` (`BannerAd.kt` + Android/iOS
actuals), the `MobileAds.initialize` call in `PanoramaApplication.kt`, the
`play-services-ads` dependency (`composeApp/build.gradle.kts` +
`gradle/libs.versions.toml`, which also had a stray duplicate `playServicesAds`
version key cleaned up in the process), the `AD_ID` permission and AdMob
`APPLICATION_ID` meta-data in `AndroidManifest.xml`, and every `BannerAd(...)`
call site in `HomeScreen.kt`, `ArticleListScreen.kt`, `ArticleDetailScreen.kt`.
RUNNING.md §4.3 rewritten to describe the removal instead of "disabled, flip
these flags to re-enable." Verified: `:composeApp:assembleDebug` succeeds with
zero remaining references to AdMob/BannerAd/AD_ID anywhere in the codebase.

---

## 2026-07-29 — Native capabilities for App Store 4.2 resubmission

Apple rejected the iOS submission under **Guideline 4.2 (Minimum Functionality)**
("just displays a website"). Added four things to strengthen the resubmission:

- **Offline bookmark image caching** (`data/local/BookmarkImageCache.kt` +
  `util/BookmarkCacheDir.kt`): bookmarked articles now cache their featured image
  and every inline content image to a dedicated, OS-non-purgeable directory
  (Android `filesDir`, iOS Application Support) — not Coil's own evictable
  50 MB LRU cache, which could silently drop a bookmark's images under
  storage pressure. `NetworkImage` prefers the cached local copy when present.
  Wired to sync automatically on every change to `BookmarkStore.bookmarks` via
  a `LaunchedEffect` in `App.kt`.
- **Push notifications** (Firebase Cloud Messaging, topic-based — no per-device
  token database): `PanoramaMessagingService.kt` (Android) + `AppDelegate` in
  `iOSApp.swift` (iOS), both subscribing to the `new_articles` topic at launch.
  Both no-op safely without real Firebase config (`google-services.json` /
  `GoogleService-Info.plist`), matching the existing keystore.properties
  pattern of "missing config → feature skipped, not a crash". See
  `wordpress-integration/push-on-publish.php` for the WordPress-side trigger
  (dependency-free PHP, hand-signs the FCM HTTP v1 JWT via raw OpenSSL since
  most WP hosting has no Composer access) and RUNNING.md §4.4 for full setup.
- **iOS Home Screen widget** (`iosApp/PanoramaWidget/`): new WidgetKit
  extension target showing the latest headline, refreshing hourly. Fetches
  directly from the WordPress REST API in Swift rather than linking the shared
  Kotlin/Ktor stack — simpler and safer inside a widget's tight memory/time
  budget. No configuration needed; builds automatically with `iosApp`.
- **App Review resubmission note** drafted in `app-previews/app-store-listing.md`
  for the "Notes" field in App Store Connect.

All changes verified: `:composeApp:assembleDebug`, `compileKotlinIosSimulatorArm64`,
and a full `xcodebuild` of `iosApp` (with the widget embedded) all succeed; the
app was installed and launched in the iOS Simulator without crashing both with
and without real Firebase config present.

---

## 2026-07-23 — Preview APK (signed, sideloadable)

- Added `build-preview-apk.bat` — one command builds a **signed release APK** and
  copies it to `dist\panorama-preview.apk`. Installs on any phone (Android 7.0+) by
  tapping the file; no Developer Options / USB debugging / adb needed.
- Generated `preview-keystore.jks` + `keystore.properties` (internal test signing;
  git-ignored) so the release variant signs automatically.
- Fixed the unix `gradlew` script (JVM-options quoting bug that broke CLI builds).
- Built & verified: `gr.panoramapolihnitou.app` v1.0.0, ~17 MB, APK Signature v2 = valid.
- RUNNING.md §3.0 documents the preview-APK workflow.

---

## 2026-07-23 — Banner ads (AdMob)

- Added a cross-platform, drop-in `BannerAd` slot (`ui/ads/BannerAd.kt`) with an
  `AdConfig` (master `adsEnabled` switch + `bannerAdUnitId`).
- **Android:** real AdMob banner via `AdView` (`play-services-ads`), SDK initialised
  in `PanoramaApplication`, AdMob App ID + `AD_ID` permission in the manifest (Google
  test ids by default).
- **iOS:** documented no-op stub (`BannerAd.ios.kt`) until the Google Mobile Ads iOS
  SDK is linked — keeps shared code compiling.
- Placed banners in the home feed (between sections + end), category lists (under the
  slider), and the bottom of each article. `BannerAd(Modifier…)` can be dropped anywhere.
- RUNNING.md §4.3 documents going live with real ad ids and iOS wiring.

---

## 2026-07-23 — Typography, tags, per-page menu, category hero, font scaling

- **Ubuntu font** everywhere: bundled `Ubuntu-Light/Regular/Medium/Bold` TTFs (full
  Greek coverage) in `commonMain/composeResources/font/`; `Type.kt` builds an Ubuntu
  `FontFamily` and applies it to the whole Material 3 type scale.
- **Uppercase without accents:** `removeGreekAccents` is now applied before every
  `.uppercase()` (top bar titles, section headers, category labels on cards, slider,
  category hero, article detail) — e.g. "ΆΡΘΡΟ" → "ΑΡΘΡΟ".
- **All tags per post:** `Article.tagNames` added (mapped from embedded `wp:term`
  where `taxonomy == "post_tag"`); the article screen shows every tag as `#chip`s.
- **Hamburger on every page:** `PanoramaTopBar` gained a trailing `actions` slot and
  always shows the menu button; the article detail screen was moved onto it, so it now
  has burger + back + bookmark + share.
- **First article as category hero:** new `FeaturedArticleCard`; `ArticleListScreen`
  renders the first item as a large hero, the rest as normal cards.
- **Adjustable font size, app-wide:** `PreferencesStore` persists a font scale
  (0.9–1.6); `FontSizeControl` (A− / % / A+ dropdown) lives in the top bar on every
  page; `App.kt` applies it by overriding `LocalDensity.fontScale`, so all text on
  home / lists / posts / static pages scales together.

---

## 2026-07-23 — Match the reference app: red theme, side drawer, icons, splash

Aligned the app with the React Native/Expo reference repo
`panosadamop/panoramapolihnitou-mobile` (theme, navigation, assets).

**Theme** — ported `src/theme/colors.js` verbatim into `ui/theme/Colors.kt`
(`PanoramaColors`): deep-red `#B22222` primary, dark-navy `#1A1A2E` drawer, amber
accent. `Theme.kt` is now light-only (the reference is `userInterfaceStyle: light`).
Android `colors.xml`/`themes.xml` updated to the red brand + red splash window.

**Navigation — bottom tabs removed, replaced by a side drawer:**
- Deleted `ui/navigation/Tabs.kt`, `CategoriesScreen`(+model), `PagesScreen`(+model),
  `StaticPageScreen`(+model).
- `App.kt` now shows the animated splash, then hosts the Voyager `Navigator` inside a
  `ModalNavigationDrawer`.
- `ui/navigation/AppDrawer.kt` replicates `DrawerContent.js` exactly: logo header on
  dark-red, main links (Αρχική / Αποθηκευμένα / Αναζήτηση), **ΠΛΗΡΟΦΟΡΙΕΣ** (Ποιοι
  Είμαστε / Επικοινωνία / Όροι Χρήσης), collapsible **ΚΑΤΗΓΟΡΙΕΣ** with dot + name +
  count badge (loaded live), footer "© 2026 Πανόραμα Πολιχνίτου".
- `DrawerController` + `LocalDrawerController` let any screen's header open the drawer.
- `ui/components/PanoramaTopBar.kt`: red header with hamburger + centered ALL-CAPS Greek
  title (accents dropped via `util/Text.kt`) + optional back / search actions.

**New screens:** `search/SearchScreen`(+model), and static `pages/WhoWeAreScreen`,
`ContactScreen`, `TermsScreen` (content ported from the reference screens). Home now
shows the featured slider + **ΣΗΜΑΝΤΙΚΑ** + **ΤΕΛΕΥΤΑΙΑ ΝΕΑ**, using the reference's
featured/important category IDs (repository `getFeatured`/`getImportant`).

**Splash** — `ui/SplashScreen.kt` reproduces `SplashScreen.js`: diagonal red gradient,
logo fade/scale/slide-in, divider, tagline "Η ενημέρωση της Λέσβου", footer; ~2.8s.

**Assets copied from the repo:**
- Android launcher icons: real `mipmap-*` PNGs (hdpi…xxxhdpi) + adaptive `anydpi-v26`
  XMLs (background `#E32B2B`), replacing the placeholder vector.
- Shared `logo.png` + `splash_icon.png` → `commonMain/composeResources/drawable/`
  (Compose resources; `Res` class generated at `gr.panoramapolihnitou.app.resources`).
- iOS `AppIcon.appiconset` → `iosApp/iosApp/Assets.xcassets/` and registered in the
  Xcode project (file ref + resources build phase).

App display name set to "Πανόραμα Πολιχνίτου".

---

## 2026-07-23 — Initial project scaffold (v1.0.0)

Created the complete Kotlin Multiplatform + Compose Multiplatform project from the
`panorama.md` specification. Summary of what was built, grouped by area.

### Decisions made up front

- **Stack: Option C — Kotlin Multiplatform**, with **Compose Multiplatform** for a
  single shared UI across Android + iOS (chosen over "shared logic + native UI" to
  minimise duplicated code).
- **Article rendering: native Compose**, parsing WordPress HTML into styled blocks
  (chosen over an embedded WebView for speed, consistency and a smaller dependency set).
- **Windows-first delivery:** Android is buildable/runnable on the developer's Windows
  PC now; full iOS sources + Xcode project are included to build later on a Mac.
- **Navigation: Voyager** — gives bottom tabs, per-tab back stacks, and lifecycle-aware
  `ScreenModel`s with minimal boilerplate.
- **DI: a tiny manual container** (`AppGraph`) instead of a framework — fewer moving
  parts, trivial to follow.
- **Bookmarks: multiplatform-settings** (SharedPreferences / NSUserDefaults) storing a
  JSON list — simple, reliable, no schema migration overhead for a small dataset.

### Build configuration

- `settings.gradle.kts`, root `build.gradle.kts` — plugin declarations, repositories.
- `gradle/libs.versions.toml` — version catalog (Kotlin 2.1, CMP 1.7.3, Ktor 3.0.3,
  Coil 3.0.4, Voyager 1.1.0-beta03, multiplatform-settings 1.2.0).
- `composeApp/build.gradle.kts` — KMP targets (androidTarget + iosX64/Arm64/SimulatorArm64
  framework `ComposeApp`), all dependencies, Android app config, debug `.debug` suffix,
  release signing wired to an optional `keystore.properties`.
- `gradle.properties` — JVM args, AndroidX, config-cache + build-cache on.
- `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.9), `gradlew` / `gradlew.bat`.
- `proguard-rules.pro` — keep rules for kotlinx.serialization + Ktor.
- `.gitignore`, `local.properties.sample`, `keystore.properties.sample`.

### Shared code (`commonMain`)

**Data layer**
- `data/model/Models.kt` — domain models `Article`, `Category`, `StaticPage`.
- `data/remote/Dtos.kt` — WordPress REST DTOs (posts/categories/pages + `_embedded`
  featured media & terms).
- `data/remote/HttpClientFactory.kt` — `ApiConfig`, lenient `ApiJson`, shared Ktor
  config (content negotiation, logging, timeouts, base URL) + `expect createHttpClient()`.
- `data/remote/WordPressApi.kt` — typed endpoints: posts (paged/filtered/search),
  sticky posts, single post, categories, pages.
- `data/remote/Mappers.kt` — DTO → domain mapping, incl. best-fit featured image size
  and category-name extraction from embedded terms.
- `data/local/BookmarkStore.kt` — persisted bookmark set exposed as a `StateFlow`.
- `data/repository/ContentRepository.kt` — single source of truth with small caches;
  featured falls back from sticky → latest posts.

**Utilities**
- `util/Html.kt` — dependency-free HTML handling: `stripHtml` for excerpts, and
  `parseHtmlToBlocks` that turns post HTML into paragraphs/headings/bullets/quotes/images
  with inline bold/italic and tappable links; HTML entity decoding incl. numeric/hex.
- `util/DateFormat.kt` — ISO date → Greek long date ("1 Μαΐου 2024").
- `util/Sharer.kt` — `Sharer` interface + `LocalSharer` CompositionLocal for native share.

**DI**
- `di/AppGraph.kt` — lazy singletons: HttpClient → WordPressApi → ContentRepository,
  and BookmarkStore.

**UI — theme & components**
- `ui/theme/` — brand colour scheme (light/dark) + reading-friendly typography.
- `ui/components/` — `StateViews` (loading/error/empty), `NetworkImage` (Coil +
  placeholder), `ArticleCard`/`ArticleRow`, `FeaturedSlider` (HorizontalPager + dots),
  `HtmlContent` (renders parsed blocks).

**UI — navigation & screens**
- `ui/navigation/Tabs.kt` — four bottom tabs (Home, Categories, Bookmarks, Pages),
  each hosting its own `Navigator`.
- `App.kt` — root composable: theme + `LocalSharer` + `TabNavigator` + `NavigationBar`.
- `ui/UiState.kt` — shared Loading/Error/Success state.
- Screens + screen models:
  - `home/` — featured slider + latest articles.
  - `articles/` — paginated (infinite-scroll) list, per category.
  - `detail/` — full article: hero image, meta, HTML body, bookmark + share actions.
  - `categories/` — category list → article list.
  - `bookmarks/` — saved articles from local storage (reactive).
  - `pages/` — static pages list + page detail.

### Android (`androidMain`)
- `MainActivity.kt` (edge-to-edge, hosts `App`), `PanoramaApplication.kt`.
- `util/AndroidSharer.kt` — `ACTION_SEND` share chooser.
- `data/remote/HttpClient.android.kt` — OkHttp engine.
- `AndroidManifest.xml`, `res/` (strings, theme, colors, adaptive launcher icon).

### iOS (`iosMain` + `iosApp/`)
- `MainViewController.kt` — `ComposeUIViewController { App(IosSharer()) }`.
- `util/IosSharer.kt` — `UIActivityViewController` share sheet.
- `data/remote/HttpClient.ios.kt` — Darwin engine.
- `iosApp/` — SwiftUI host (`iOSApp.swift`, `ContentView.swift` bridging via
  `MainViewControllerKt`), `Info.plist`, `Configuration/Config.xcconfig`, and an
  `iosApp.xcodeproj` with a "Compile Kotlin Framework" build phase.

### Documentation
- `README.md` — overview, features, architecture, structure, quick start.
- `RUNNING.md` — local dev (Windows/Mac), dev releases, Google Play + App Store publishing.
- `CHANGES.md` — this file.

### Known follow-ups / TODO
- Replace the placeholder launcher icon with production assets (Image Asset Studio) and
  add an iOS `AppIcon` asset catalog.
- Optional: pull-to-refresh, full-text search UI (the API layer already supports search),
  offline article caching (SQLDelight), analytics/crash reporting.
- Add automated tests (repository + HTML parser are the natural first targets).
