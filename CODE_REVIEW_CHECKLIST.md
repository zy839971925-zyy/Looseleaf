# Looseleaf Release Verification Checklist

> Last updated: 2026-07-18
> Scope: installability/startup repair candidate + core Compose rebuild (Tasks 1–10) verification (Task 11). A PASS below means the named command or static inspection completed; runtime checks are not inferred from build success.

## Core Compose rebuild gates (Task 11 — 2026-07-18)

| Gate | Evidence | Status |
|---|---|---|
| Focused unit matrix (Tasks 1–10) | `testDebugUnitTest` filtered to tokens, page/notebook repos, home, notebook, editor, import, search, export, settings, dark-mode, core navigation — **42 tests, 0 failures** | PASS |
| Debug Kotlin compile | `compileDebugKotlin` in same invocation — `BUILD SUCCESSFUL in 12m 32s` | PASS |
| Workflow androidTest authored | `app/src/androidTest/java/com/looseleaf/ui/CoreNotebookWorkflowTest.kt` (labels via `R.string`) | PASS (authored) |
| Connected instrumentation | `adb devices` empty; `connectedDebugAndroidTest` not run | BLOCKED — no emulator/device |
| Screenshots / visual regression | Not captured | BLOCKED — no emulator/device |
| Full unit suite / lint / assembleDebug | Not run under disk pressure (~0.7–1.1 GB free) | NOT RUN |
| Verification document | `docs/verification/2026-07-18-core-compose-rebuild.md` | RECORDED |

Do not describe the rebuild as device- or screenshot-verified. Do not claim full-suite green.

## Confirmed defects repaired

| Area | Previous defect | Repair | Status |
|---|---|---|---|
| APK signing | The previous release APK had no certificate and failed `apksigner` with `Missing META-INF/MANIFEST.MF` | External-property release signing with a dedicated RSA-4096 key | PASS — final APK verifies with APK Signature Scheme v3 |
| Activity startup | `HomeActivity.onCreate()` blocked the UI thread on an unbounded `CountDownLatch` | `Initializing / Ready / Failed` state exposed through `StateFlow`; UI renders without blocking | PASS — release Kotlin compilation and R8 build completed |
| Initialization failure | An exception before `countDown()` left the splash screen blocked forever | Failure completes `CompletableDeferred` exceptionally and renders a stable error screen | PASS — static path review |
| Widget update | Receiver used latch waiting and `runBlocking` on the broadcast thread | `goAsync()` + IO coroutine + finite timeout + `finish()` in `finally`; worker uses the same suspend update function | PASS — no `runBlocking`, `CountDownLatch`, or `waitForInitialization` remains in production source |
| Splash contract | Splash theme existed but `installSplashScreen()` was never called | Call added before `super.onCreate()`; independent splash mark and night background added | PASS — `lintVitalRelease` and release resource processing completed |
| Launcher icon | API 26+ adaptive icon foreground recursively referenced `@mipmap/ic_launcher` itself | Independent vector foreground and monochrome resources referenced by both adaptive wrappers | PASS — no recursive mipmap reference remains; resources are packaged |
| Shortcut/widget icon | Both reused the malformed adaptive wrapper | Both use independent drawable resources | PASS — release resource processing completed |

## Final artifact verification

Artifact: `app/build/outputs/apk/release/Looseleaf-v1.0.0-release.apk`

| Gate | Evidence | Status |
|---|---|---|
| Release build | `assembleRelease --no-daemon` — `BUILD SUCCESSFUL` | PASS |
| Vital lint | `lintVitalRelease` — `BUILD SUCCESSFUL` | PASS |
| ZIP integrity | `unzip -t` — no compressed-data errors | PASS |
| Package parsing | `aapt dump badging` reports `com.looseleaf`, version `1.0.0`, launcher `HomeActivity` | PASS |
| SDK declaration | min API 33, target API 34, compile API 34 | PASS |
| ABI packaging | `arm64-v8a`, `armeabi-v7a`, `x86_64` | PASS |
| APK signature | `apksigner verify --verbose --print-certs` | PASS — one v3 signer |
| Certificate SHA-256 | `ca9a791aa1bbc3c9d147b842e299b3079459910afa14aeb1ac515a1d316f41dc` | RECORDED |
| ZIP alignment | `zipalign -c -p -v 4` | PASS |
| Native library alignment | all packaged `.so` files are stored and offset modulo 16384 is zero | PASS |
| APK SHA-256 | `fcbbb825463df8e6aad89c5ff1936856bf61680e7576c27ae28ff7ca2c527b5b` | RECORDED |

## Test status

`testReleaseUnitTest` executed 45 cases: **38 passed, 7 failed**. The 44 `ContentSplitEngineTest` failures are pre-existing and unchanged. The new `SearchNavigationTest` validates the nullable LongType crash fix.

Failed cases:

1. threshold-of-3 blank-line split
2. Markdown chapter title extraction
3. special-character/unicode blank-line expectation
4. BOTH-mode Markdown title extraction
5. empty-content ordinal title in NONE mode
6. long-title ellipsis in NONE mode
7. repeated-line deduplication expectation

## Runtime compatibility matrix

No emulator, system image, or physical device is currently connected to this machine. Therefore installation, cold-start, logcat and visual launcher checks remain unexecuted.

| Runtime | Build-time status | Install/startup status |
|---|---|---|
| Android 13 / API 33 | Supported minimum; static APK checks pass | NOT TESTED — no runtime available |
| Android 14 / API 34 | Current compile/target SDK; static APK checks pass | NOT TESTED — no runtime available |
| Android 15 / API 35 | Target-34 forward-runtime candidate | NOT TESTED — SDK image/device unavailable |
| Android 16 / API 36 | Target-34 forward-runtime candidate; `.so` ZIP entries are 16 KiB aligned | NOT TESTED — SDK image/device unavailable |

Running a target-34 application on API 35/36 is not equivalent to validating target-35/36 behavior changes. Do not describe this candidate as Android 13–16 runtime-verified until the exact signed APK completes clean install, cold launch and logcat checks on those runtimes.

## Remaining release blockers

- At least one API 33+ clean install and cold-start observation is still required before calling the artifact device-verified.
- Visual launcher, themed icon, splash and widget rendering need runtime screenshots.
- Seven content splitting unit tests remain failing.
- `.fallbackToDestructiveMigration()` can erase local note metadata on a future unmatched schema upgrade; a real migration plan is still required.
