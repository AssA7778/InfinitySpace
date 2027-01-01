# Building Infinity Space

Use the repository root. The active modules are `:app` and `:lib`. Use JDK 17 for Gradle, Java 8 source compatibility, SDK platform 34, Build Tools 30.0.3 and NDK 21.4.7075529 (r21e). Both modules compile against 34. The host targets 33, minimum 21. The checked-in Gradle 7.5 wrapper verifies its distribution. AGP 7.4.2 warns that it was tested through SDK 33. A coordinated AGP and wrapper upgrade remains separate work.

## Linux build

Set `JAVA_HOME` to JDK 17 and `ANDROID_HOME` to your SDK. Use Android Studio's SDK Manager or the command-line tools. Review the SDK licenses when prompted. Bash, Git, Python 3 and GNU coreutils are required for the artifact script.

```bash
sdkmanager "platform-tools" "platforms;android-34" "build-tools;30.0.3" "ndk;21.4.7075529"
./gradlew --version
./scripts/build-apks.sh
(cd build/phase1 && sha256sum -c SHA256SUMS)
```

The script runs the library tests, assembles the host, runs both lint tasks and checks signatures, ZIP alignment, launcher, command receiver protection and ELF architectures. It stages the two deliverables, SHA256SUMS and build.log under `build/phase1/`. The logs include the checked-out commit. Debug signing keys are generated locally. Checksums and signers can differ across clean machines. Never publish a private signing key.

On Windows, use `gradlew.bat :lib:testDebugUnitTest :app:assembleDebug :app:lintDebug :lib:lintDebug` for the Gradle portion. All four debug APKs are in `app/build/outputs/apk/debug/`. The suffixes are arm64-v8a, armeabi-v7a, x86_64 and universal. Native-only builds use `./gradlew :lib:externalNativeBuildDebug`. After changing native code, run `./gradlew :app:clean :lib:clean` before rebuilding. Library incremental Java compilation is disabled because resolving framework shadows against android.jar alone loses ActivityOptions.SceneTransitionInfo.

## Downloads and CI

[Build workflow](https://github.com/AssA7778/InfinitySpace/actions/workflows/build.yml) runs on pushes to any branch and supports manual dispatch. The repository must have Actions enabled, especially on forks. Manual dispatch requires a workflow on the default branch. Each successful run retains **InfinitySpace-debug** (two APKs and SHA256SUMS) and **InfinitySpace-logs** (build log, test XML and lint reports) for 14 days. The logs step also runs after a failed build if files exist. The workflow token only needs read access to repository contents.

## Install on a disposable device

Use one APK. Choose arm64-v8a for a matching device or universal for any of the three packaged ABIs.

```bash
adb shell getprop ro.product.cpu.abilist
adb install -r build/phase1/InfinitySpace-arm64-v8a.apk
adb shell am start -W -n io.va.exposed64/io.virtualapp.splash.SplashActivity
adb shell dumpsys activity activities | grep NewHomeActivity
adb logcat -b crash -d
```

The application ID remains `io.va.exposed64`. A copy signed by a different key cannot update an existing installation. Use a separate device or profile for testing. Uninstalling the host deletes its local clones. Do not use valuable accounts or untrusted APKs with this debug build.

A splash screen alone is insufficient. Verify the home screen and the `:x` provider, clone a disposable test app, launch it, write a marker, restart and verify the marker. Repeat for two virtual users, then clear and remove one and verify the other. See [audit](PHASE_1_AUDIT.md) for limitations.
