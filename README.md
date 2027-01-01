# Infinity Space

An experimental, non-root Android host for running additional instances of applications. This is the Phase 1 baseline of a VirtualApp fork. It retains the existing Java, Binder and JNI architecture. The original host application ID is `io.va.exposed64`.

**For disposable test data only.** Guest processes share the host Android UID and permissions. This build does not provide an OS security boundary. Xposed module loading and online plugin installation are not included. Do not rely on unlimited concurrency, hardware compatibility or production signing.

[Download the verified Phase 1 APKs, checksums and build log](https://github.com/AssA7778/InfinitySpace/tree/98895d9e3fd6c3e3b5ed31e318d83cb1d4fa0e62). See the [validation record](docs/PHASE_1_AUDIT.md#phase-1-validation-record) for exact coverage.

## Build and verify

Use JDK 17, Android SDK 34, Build Tools 30.0.3 and Android NDK 21.4.7075529. From this checkout with `ANDROID_HOME` configured, run

```bash
./scripts/build-apks.sh
(cd build/phase1 && sha256sum -c SHA256SUMS)
```

The output directory contains **InfinitySpace-arm64-v8a.apk**, **InfinitySpace-universal.apk**, **build.log** and **SHA256SUMS**. Both APKs are debug signed. The universal build includes arm64-v8a, armeabi-v7a and x86_64. See [BUILD](docs/BUILD.md) for SDK installation, GitHub Actions downloads and device checks.

## Project guide

- [Phase 1 audit](docs/PHASE_1_AUDIT.md) covers clone and process limits, security and storage.
- [Roadmap](DEVELOPMENT_ROADMAP.md) covers independent clone data, resource management, UX and device testing.
- [Architecture](docs/ARCHITECTURE.md) describes the host, service process and guest processes.
- [Known issues](docs/KNOWN-ISSUES.md), [fix history](docs/FIXES.md) and [changelog](docs/CHANGELOG.md) include reports from the original fork. Those device results do not certify the current APKs.

Only `:app` and `:lib` are included. No root, separate plugin APK or Xposed installer is required. The initial validation target is Android 14 ARM64 including Xiaomi, Redmi and POCO on HyperOS.

## Credits

- Based on [VirtualApp](https://github.com/asLody/VirtualApp) by asLody
- Xposed integration from [VirtualXposed](https://github.com/nicehash/VirtualXposed) by weishu
- [And64InlineHook](https://github.com/nicehash/And64InlineHook) for ARM64 inline hooking
- [fbjni](https://github.com/nicehash/fbjni) — Facebook JNI helpers
- [Epic](https://github.com/nicehash/epic) — ART method hooking for Xposed

## License

[Apache License 2.0](LICENSE)
