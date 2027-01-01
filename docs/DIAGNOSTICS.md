# Reproducing a clone launch failure

With JDK 17, Android platforms 30 and 34, Build Tools 30.0.3 and NDK 21.4.7075529 installed, run the following from the repository root.

```sh
bash gradlew assembleDebug test -Pdiagnostic
```

The manual Build Debug APKs workflow has the same diagnostic option. The ARM64 artifact contains the file matching `app/build/outputs/apk/debug/*-arm64-v8a.apk`. This debug build is labeled **Infinity Space Diagnostics** and uses `io.va.exposed64.diagnostics`. It omits legacy Xposed modules and their logging service. The default build keeps the original package name and module integration.

Install the diagnostic app alongside the original. Do not remove the original, clear data or import live credentials. Create a fresh clone of the same installed version of the affected app. Launch it once and note the time. Reopen the diagnostic launcher and select **Settings → Diagnostics → Export file** or **Copy report**. Review the report before sharing. The system clipboard and any exported files are outside app-private storage.

## Reading the report

Match a launch to its guest binding by hashed package and virtual user, then match the PID and time with Android exit history. A PID can be reused. A Java exception immediately before a self exit can mean the host's guest crash handler terminated the process. A self exit alone does not establish an intentional virtualization rejection. Native crash, low memory, signal and ANR are separate Android reasons. Android may omit older events. The journal rolls over at 128 KiB and excludes exception messages, paths, intent contents and raw log buffers. App and library class names may still identify software.

## Device checks

- Launch a known working clone and the affected clone on Android 14 ARM64. Repeat cold and warm starts.
- Run two disposable clones at once. Set distinct preferences or test logins. Reopen both and verify that each keeps its own data. Test stopping one while the other remains running.
- Exercise a browser sign-in callback with a test account, a secondary WebView process, provider initialization and a split APK containing ARM64 native code.
- Compare behavior with a direct launch outside the container. Record an explicit refusal separately. Do not circumvent account, device or integrity checks.

For deeper triage with an authorized device, inspect `adb logcat -b crash -d` and `adb shell dumpsys activity exit-info io.va.exposed64.diagnostics` locally. Raw system logs can contain credentials. Do not attach them without review and redaction.

## Android 14 shortcut query

On Android 14, ShortcutManager.getPinnedShortcuts calls IShortcutService.getShortcuts with the publisher package, match flags and Android user ID. Android checks the caller UID. A guest package is not the publisher associated with the container UID. Version 1.0.1 handles the guest's own unified query locally. There is no per-clone shortcut index, so the result is empty. The query neither reads the host's shortcuts nor modifies pinned icons.

When retesting an updated diagnostic installation, inspect only new entries. The old journal and Android exit history survive an update. Look for "guest shortcut query: local empty list" and check whether the guest stays open past login. Reopen the app once to check session persistence.
