# Infinity Space development roadmap

## Phase 1 — reproducible Android baseline

Use the existing Java, Binder and JNI engine. Build the ARM64 and universal debug APKs, check signatures, native payloads, unit tests and lint, and publish build evidence. Keep the application ID for compatibility. See [build instructions](docs/BUILD.md) and [audit](docs/PHASE_1_AUDIT.md). A signed build alone does not establish guest compatibility.

**Device gate before scaling** — run on stock Android 14 ARM64, then Redmi, Xiaomi and POCO on HyperOS without root or disabled platform protections. Record device, build fingerprint, APK digest, app version and outcomes. Exercise a small test app with local state and a split APK. Verify cold launch, process death, restart, rotation, keyboard input, notifications denied, scoped storage, default battery policy, background return and reboot. Compare two clones against the original. Reject changes that lose either clone's data.

## Phase 2 — unlimited logical clone management and independent storage

- Give every logical clone a persistent ID distinct from package, display order, recyclable virtual user ID and process slot. Store an indexed mapping to package, user, label, storage generation and lifecycle state. Migrate existing (package, user) records transactionally. Preserve a rollback snapshot.
- Scale the catalog to available storage without an arbitrary product cap. Do not equate logical count with running processes. Validate UID arithmetic before allocation, handle gaps and reservations, and prevent reuse until cleanup completes. Page large lists instead of returning whole catalogs over Binder.
- Define private internal, external and device-protected roots per clone. Remove unintended media sharing. Make sharing explicit with document grants. Namespace database, preferences, WebView, account, job, shortcut and notification identifiers. Validate all paths and avoid following symlinks. Document residual shared-UID risks.
- Serialize create, clear, remove and update per package with recovery after process death or low storage. Preserve other clones' state, retain the shared APK until the last reference, and define signer rotation and split update rules.
- Gate on different markers in two instances surviving host restart, clearing one without uninstalling it, removing the original virtual user, recreating a deleted slot without stale data, and catalog tests at 100 and 1,000 records. Include mismatched signer and interrupted migration tests.

## Phase 3 — batch creation, concurrent execution and resource management

- Add quantity and naming controls, storage estimates, a persistent work queue, per-item progress, cancellation, retry and deduplication. Replace the nine-selection limit only after testing bounded batches.
- Use a bounded process allocator with leases per guest process, foreground protection, queued starts and graceful eviction. Replace the kill-all threshold. Handle multiprocess guests, stale Binder records, Android memory pressure and HyperOS background termination.
- Test simultaneous launches, request bursts beyond the slot count, failed installs and low disk. Record launch latency, memory, process count and battery impact. No unrelated foreground clone should die when the pool fills.

## Phase 4 — Liquid Glass, localization and shortcuts

- Design the Liquid Glass interface around stable clone IDs. Provide grouped search, status, batch controls and accessible confirmations. Support dark mode, large fonts, high contrast, reduced transparency and a low-cost opaque fallback.
- Externalize text for English and Persian. Validate RTL mirroring, mixed-direction package names, pluralization and Persian numerals with screen readers.
- Add pinned home screen shortcuts per clone with validated opaque identifiers, unique labels and icons. Revoke stale shortcuts on deletion and test launcher behavior on HyperOS. Never launch a replacement clone through a recycled shortcut.

## Phase 5 — biometric lock, backup and restore

- Gate home, shortcuts, shares, recents and notification entry through a single lock policy using BiometricPrompt and Android Keystore. Handle cancellation, key invalidation and recovery. Guard snapshots in recents.
- Export a quiesced, versioned clone backup through the Storage Access Framework. Use authenticated encryption from established libraries, exclude device-bound keys and tokens, and describe unsupported guest credentials.
- Validate archive paths, signer identity, version, available space and integrity before restoring to staging. Allocate fresh IDs on conflicts. Test wrong credentials, corruption, interruption and rollback. A failed restore must leave existing clones untouched.
