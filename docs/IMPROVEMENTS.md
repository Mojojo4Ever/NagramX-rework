# NagramX-rework: codebase study and improvements

**Date:** 2026-12-14
**Scope:** a study of the fork plus improvements that do not change features: build and CI, security and privacy, robustness, tests.
**Base:** `risin42/NagramX` `dev` at `2db685af0`. Upstream is archived ("no further updates"), so fixes now land here.

---

## 1. What the codebase is

NagramX is the official Telegram Android client with three generations of third-party changes on top.

| Layer | Package / path | Size | Role |
|---|---|---|---|
| Telegram Android | `org.telegram.*` | 1,891 files, ~1.46 M lines | The client itself: UI (`org.telegram.ui`), messaging, storage, MTProto |
| NekoX / Nekogram | `tw.nekomimi.nekogram.*` | 166 files, ~40 k lines | Settings screens, translators, filters, helpers, bookmarks, emoji packs, Shamsi calendar |
| Nagram | `xyz.nextalone.nagram.*` (Kotlin) | 8 files, ~2.4 k lines | `NaConfig` (231 settings) and helpers |
| AyuGram | `com.radolyn.ayugram.*` | 27 files, ~6 k lines | Saved deleted/edited messages (Room DB, schema v26), ghost mode, last-seen |
| Vendored libraries | `com.google.android.exoplayer2`, `org.webrtc`, `androidx.recyclerview`, `me.vkryl` | ~1,050 files | Patched copies of upstream libraries |
| Native | `TMessagesProj/jni` | C/C++ | `tgnet` (MTProto), BoringSSL, ffmpeg, SQLite, WebRTC/VoIP, rlottie, opus, libvpx, dav1d, prebuilt `tde2e` |

How the parts fit together:
- **Settings** are `ConfigItem`s. 98 are declared in `NekoConfig.java` and 231 in `NaConfig.kt`, stored in the `nkmrcfg` SharedPreferences file and rendered by the `tw/nekomimi/nekogram/settings/*Activity` screens.
- **Feature hooks** are calls inserted into Telegram's own classes (e.g. `ChatActivity`, `ApplicationLoader`, `LocaleController`) that reach the fork packages.
- **Translation** is a set of providers in `translate/source`: Google (app/web/cloud), DeepL, Microsoft, Yandex, Lingo, TranSmart, Telegram, LLM (OpenAI-compatible, Gemini, …).
- **Transcription** (`helpers/TranscribeHelper`) uses Telegram Premium, Cloudflare Workers AI, Gemini or OpenAI-compatible APIs.
- **Deleted/edited messages** are saved by `AyuMessagesController`, which writes through Room DAOs (`AyuData`) to a local DB with migrations 21→26.
- **Remote metadata and updates** are read from the Telegram channel `nagramx_remote_metadata` (`helpers/remote/*`).

## 2. How it builds

- Gradle 9.7.1 wrapper, AGP 9.3.1 (from `buildSrc`), Kotlin, Java 21 target, `compileSdk 37`, `targetSdk 36`, `minSdk 27`.
- NDK `27.2.12479018` and CMake `3.31.6+` for `jni/CMakeLists.txt`. x86 ABIs also need `nasm`.
- `NATIVE_TARGET` (env) picks the ABI split: empty → `arm64-v8a` + `x86_64`, `universal` → all four plus a universal APK, `SKIP` → no native build (Java/Kotlin only, for quick checks).
- Secrets come from `local.properties` or the base64 `LOCAL_PROPERTIES` env var: `TELEGRAM_APP_ID/HASH`, `KEYSTORE_PASS`, `ALIAS_NAME`, `ALIAS_PASS`, and now `CRASHLYTICS_ENABLED`.
- CI workflows:
  - `pr.yml`: arm64 debug build plus unit tests.
  - `staging.yml` (push to `dev`) and `canary.yml` (push to `canary`): universal staging build.
  - `release.yml` (push to `main`): universal release build.
  - The last three upload to Telegram through `Tools/scripts/upload.py` when the bot secrets are present.
- Common Android setup lives in `.github/actions/setup-android-build`.

Local build on Windows (verified):
```
set JAVA_HOME=<JDK 21+>
set GRADLE_OPTS=-Djava.net.preferIPv4Stack=true   # only needed where IPv6 to github.com is broken
set NATIVE_TARGET=arm64-v8a
gradlew TMessagesProj:assembleDebug               # ~24 min first build; no secrets needed
gradlew TMessagesProj:testDebugUnitTest           # JVM unit tests
```

## 3. Findings and what was done

Status key: ✅ fixed · 📝 documented, not changed · ⏸ needs a decision

### A. Security and privacy (PR #1)
| # | Finding | Status |
|---|---|---|
| A1 | The settings export excluded API keys by name only (`…Key`, `…Token`, `…AccountID`). Correct today, but a new `…Secret`/`…Password` setting would have leaked. | ✅ `SettingsBackupHelper.isSecretSettingKey()` also matches `ApiKey`/`Keys`/`Secret`/`Password`/`Credential`. Tested. |
| A2 | `BingTranslatorRaw` wrote the full Bing key and token to the debug log. | ✅ Masked to the last 2 characters. |
| A3 | `google-services.json` belongs to the upstream Firebase project `nagram-x`, so builds with the same package ID reported crashes there. | ✅ Crashlytics is opt-in at build time with `CRASHLYTICS_ENABLED=true`. |
| A4 | Workflows put secrets in shell via `${{ secrets.* }}`, and most had no `permissions:` block. | ✅ Secrets go through `env:`, and every workflow has `permissions: contents: read`. |
| A5 | Unpinned actions, and an unpinned `git+` pyrogram dependency from an archived owner. | ✅ All pinned to commit SHAs, and Dependabot added (actions + Gradle, weekly). |

### B. Build and CI (PR #2)
| # | Finding | Status |
|---|---|---|
| B1 | `TELEGRAM_APP_ID/HASH` env vars were ignored without a `local.properties`. | ✅ |
| B2 | Debug builds required the release keystore passwords, which `pr.yml` worked around with `sed`. | ✅ They fall back to the debug key when the passwords are absent. |
| B3 | Upload jobs failed on forks without bot secrets. | ✅ They're skipped instead. |
| B4 | `upload.py` raised `IndexError` with 2 or 3 arguments (off-by-one guards). | ✅ |
| B5 | The same Android setup steps were copied into 4 workflows. | ✅ Composite action, −77 lines. |

### C. Robustness (PR #3)
| # | Finding | Status |
|---|---|---|
| C1 | The Gemini transcription API key was sent in the URL query (`?key=`). | ✅ Moved to the `x-goog-api-key` header. |
| C2 | `TranscribeHelper` used an unbounded `newCachedThreadPool()`. | ✅ Now a bounded pool of 3; idle threads time out. |
| C3 | `EmojiHelper.pendingDeleteEmojiPackId` was polled across threads without `volatile`. | ✅ Made `volatile`. The two raw threads stay on purpose: one waits for the other, so a single serial queue would deadlock. |
| C4 | Swallowed `InterruptedException` (`AyuSavePreferences`), plus silent failures in filter loading and settings import. | ✅ The interrupt flag is restored, and errors are logged. |
| C5 | `AyuData` uses `allowMainThreadQueries()`, and e.g. `ChatActivity` calls `hasAnyRevisions` on the UI thread. | 📝 These are single indexed lookups, and making them async would mean restructuring Telegram UI code. Revisit if StrictMode shows slow queries. |
| C6 | About 50 empty `catch {}` blocks remain, mostly in settings-cell and UI code where silence is fine. | 📝 |

### D. Tests (PR #4)
| # | Finding | Status |
|---|---|---|
| D1 | There were no tests at all, and `NATIVE_TARGET=SKIP` disabled every `*test*` task. | ✅ JUnit 4 setup, 13 JVM tests, run in `pr.yml`. |
| D2 | **Bug:** `PersianDate.isLeap()` missed the year-12 leap year of the 33-year cycle (1387, 1420, …). `toJalali`/`toGregorian` carried hard-coded patches for 1989 and every 4th year from 2029. Against the reference algorithm, 1990–2040 had 82 wrong `toJalali` days (early 2009, and 20 Mar 2029/2033/2037 shown in the previous year) and 654 wrong `toGregorian` days. | ✅ Rewritten with the standard Julian-Day-Number conversion (jalaali-js). 4 of 5 new tests fail on the old code. |
| D3 | No Room migration test for schema 21→26. Exported schemas exist in `TMessagesProj/schemas/`. | ✅ Instrumented `AyuMigrationsTest`: builds databases from `21.json`…`25.json`, upgrades them through Room with the app's migrations (now in `AyuMigrations`), and checks the result against `26.json` and that saved messages survive. Room's `room-testing` helper is not used: it needs kotlinx-serialization 1.8 and the app pins 1.7.3. |

## 4. Needs a decision (not changed: would change behaviour)

- ⏸ **Cloud settings backup includes API keys.** `CloudSettingsHelper` calls `backupSettingsJson(true, 0)`, which includes keys, so LLM, DeepL and Cloudflare credentials are stored in the user's Telegram cloud. The file export asks the user and the cloud backup does not.
- ⏸ **Fork identity.** The package `nu.gpu.nagram`, the upstream `release.keystore` (passwords unknown), the update channel `nagramx_remote_metadata`, the About links (`github.com/risin42/NagramX`, `@NagramX`, Crowdin) and `google-services.json` all point at the archived upstream. A rebrand would need a new application ID, a new keystore, a new update source and a new Firebase config.

## 5. Dependencies (report only)

These are old or abandoned, mostly inherited from Telegram Android. Upgrading them can change behaviour, so each needs its own change and testing:

| Dependency | Version | Note |
|---|---|---|
| `com.stripe:stripe-android` | 2.0.2 | From 2016; payments UI |
| `com.android.billingclient:billing` | 7.1.1 | Google Play requires newer versions for Play-distributed apps |
| `com.google.android.gms:play-services-vision` | 20.1.3 | Deprecated in favour of ML Kit |
| `androidx.biometric:biometric` | 1.1.0 | Old; newer releases fix device quirks |
| `org.nanohttpd:nanohttpd` | 2.3.1 | Abandoned (2016) |
| `io.noties.markwon:*` | 4.6.2 | Unmaintained |

Dependabot (added in PR #1) opens weekly PRs for Gradle and actions. Treat them as proposals and merge them one at a time after a build.

## 6. Verification record

| Check | Result |
|---|---|
| `NATIVE_TARGET=SKIP gradlew TMessagesProj:compileDebugJavaWithJavac` (PR #1) | BUILD SUCCESSFUL |
| Full `NATIVE_TARGET=arm64-v8a gradlew TMessagesProj:assembleDebug` (A + B + C, no secrets) | BUILD SUCCESSFUL in 23m 41s; 71 MB APK with `libtmessages.49.so`; signed `CN=Android Debug` |
| `gradlew TMessagesProj:testDebugUnitTest` on merged `dev` | 13 tests, 0 failures |
| `pr.yml` on PRs #1–#4 | all passed |
| `AyuMigrationsTest` on emulator (API 34 x86_64, arm64 APK) via `am instrument` | 3 tests OK; with the 24→25 `EditedMessage.forwards` column removed on purpose, 2 of 3 fail ("Migration didn't properly handle: EditedMessage") |
| Emulator smoke test (translation, transcription, deleted messages, backup/restore) | not done yet |
