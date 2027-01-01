# Project Architecture

This document describes the high-level architecture of VirtualApp, the module structure, and how the key subsystems interact.

---

## Overview

Infinity Space loads guest applications into Android processes declared by the host. A virtual UID is an engine identifier. All of these processes run as the host's Android UID.

```
Host UI       SplashActivity -> NewHomeActivity -> ListAppFragment / InstallerActivity
                                      |
                                VirtualCore + Binder
                                      |
Server :x     BinderProvider -> VAppManagerService, VPackageManagerService,
                               VUserManagerService, VActivityManagerService
                                      |
Guest :pN     StubCP -> VClientImpl -> Java and native compatibility layers
                                      |
                                Guest application
```

## Module Structure

### `app/` — Host Application

The user-facing Android application.

| Path | Purpose |
|------|---------|
| `src/main/` | All code: `SplashActivity`, `NewHomeActivity`, settings, UI |
| `build.gradle` | compileSdk 34, targetSdk 33, applicationId `io.va.exposed64` |

**Key classes:**
- `XApp` — Application entry point. Starts VirtualCore before application initialization.
- `NewHomeActivity` — Main screen showing cloned apps (Material Design, clean grid).
- `ListAppActivity` — Clone app selection with search/filter.
- `SettingsActivity` — App and task management.
- `SplashActivity` — Launch screen with app icon and branding.

### `lib/` — Virtual Engine Library

The core virtualization engine, compiled as an Android library.

| Path | Purpose |
|------|---------|
| `src/main/java/com/lody/virtual/` | Java virtualization engine |
| `src/main/java/android/app/` | AOSP class stubs/proxies (ClientTransactionHandler, etc.) |
| `src/main/java/mirror/` | Reflection mirror classes for hidden APIs |
| `src/main/jni/` | Native C/C++ code → `libva++.so` |
| `build.gradle` | compileSdk 34, targetSdk 33, NDK 21.4.7075529 |

### `lib/src/main/jni/` — Native Code

| Directory | Purpose |
|-----------|---------|
| `A64Inlinehook/` | ARM64 inline function hooking (modified for BTI) |
| `Foundation/` | `VMPatch.cpp` (JNI hooks), `IOUniformer.cpp` (path redirect) |
| `Jni/` | `VAJni.cpp` (JNI bridge, native method registration) |
| `Substrate/` | Cydia Substrate (x86/ARM32 hooking) |
| `fb/` | Facebook JNI (fbjni) helper library |

## Key Subsystems

### 1. Package Management

**Server side:** `VAppManagerService` → `PackageParserEx` → `PackageParserCompat`

- Apps are installed by copying APKs to `/data/user/0/<host>/virtual/data/app/<pkg>/`
- `PackageParserCompat` calls Android's hidden `PackageParser` via reflection/mirrors
- Parsed package info is serialized to a cache file (Parcel format)
- On Android 14+, mirrors may fail → `PackageParserCompat34` does pure-reflection fallback
- Cache corruption triggers re-parse from the original APK

### 2. Process Virtualization

**`VClientImpl`** manages virtual process lifecycle:

1. `bindApplication()` — fakes `ApplicationInfo`, package name, UID for the cloned app
2. Loads the app's ClassLoader and replaces the context
3. Injects hook stubs (see below)
4. Starts the guest application in its assigned virtual user context.

### 3. Hook Layer (Java)

**Method Proxy Stubs:** Located in `com.lody.virtual.client.hook.proxies.*`

Each system service (`ActivityManager`, `PackageManager`, `StorageManager`, etc.) has a `MethodInvocationStub` that intercepts Binder calls and redirects them through VirtualApp's service implementations. Key stubs:

| Stub | Service | Purpose |
|------|---------|---------|
| `ActivityManagerStub` | `IActivityManager` | Activity launch, task management |
| `PackageManagerStub` | `IPackageManager` | Package queries, permissions |
| `MountServiceStub` | `IStorageManager` | Volume list, storage paths |
| `AccountManagerStub` | `IAccountManager` | Account isolation |

**TransactionHandlerProxy:** Intercepts `ClientTransaction` lifecycle callbacks (`handleLaunchActivity`, `handleResumeActivity`, etc.) to transform stub activities into real cloned app activities.

### 4. Hook Layer (Native)

**`libva++.so`** — loaded into every virtual process via `System.loadLibrary`:

| Component | What it hooks | How |
|-----------|---------------|-----|
| `IOUniformer` | 15 libc functions (`faccessat`, `fstatat`, `mkdirat`, etc.) | `And64InlineHook` — patches function prologues to redirect to custom implementations that rewrite file paths |
| `VMPatch` | `Binder.getCallingUid()`, `DexFile.openDexFileNative()`, `Camera.native_setup()`, `AudioRecord.native_checkPermission()` | ArtMethod pointer swap — replaces the JNI function pointer inside the ArtMethod structure |
| `And64InlineHook` | (Hooking engine) | Writes `BTI jc; LDR X17; BR X17; <addr>` over function prologues, saves originals to trampoline pool |

### 5. IO Redirection

`IOUniformer.cpp` redirects file system paths so that cloned apps see:
- Their own data directory instead of the host's
- Virtual SD card paths
- Correct `/proc/self/` information

Uses direct syscalls (`syscall(__NR_newfstatat, ...)` on 64-bit, `syscall(__NR_fstatat64, ...)` on 32-bit) in hook implementations to avoid recursive hooking.

## Process model and data layout

Android starts the declared host processes through the normal application lifecycle. The main process owns the UI, `:x` hosts services, and `:p0` through `:p49` are reusable process slots. Slots are allocated by guest process name and virtual UID. The number of logical installations is independent of slot count. See [the audit](PHASE_1_AUDIT.md) for the low-slot kill-all policy.

Under the host data directory, VEnvironment uses the following paths.

| Path | Scope |
| --- | --- |
| `virtual/data/app/<pkg>/` | Shared package code, native libraries and metadata |
| `virtual/data/user/<userId>/<pkg>/` | Per-user guest data, with a link to shared libraries |
| `virtual/opt/` | Optimized code cache |
| `virtual/vsdcard/<userId>/` | Internal fallback for the virtual SD card |

VClientImpl attempts external path redirection, with explicit public-directory exceptions. The virtual SD card is shared within each virtual user. Package-specific external data uses a separate root with fallback locations. These are compatibility mechanisms with documented isolation gaps.
